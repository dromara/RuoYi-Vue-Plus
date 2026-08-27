package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDrainageUserLevelEnum;
import org.dromara.gis.enums.GisEnterpriseTypeEnum;
import org.dromara.gis.enums.GisImportResultStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 排水户基础信息Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisEnterpriseServiceImpl implements IGisEnterpriseService {

    private static final int IMPORT_LOG_REMARK_MAX_LENGTH = 2000;
    private static final String IMPORT_LOG_TRUNCATED_SUFFIX = "...（内容过长，完整清单见导入结果弹窗）";

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisEnterpriseArchiveMapper archiveMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final BusinessCodeService businessCodeService;
    private final GisAuditLogService auditLogService;
    private final JsonMapper jsonMapper;

    /**
     * 查询排水户基础信息。
     *
     * @param enterpriseId 排水户ID
     * @return 排水户基础信息
     */
    @Override
    public GisEnterpriseVo queryById(Long enterpriseId) {
        return enterpriseMapper.selectVoById(enterpriseId);
    }

    /**
     * 分页查询排水户基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排水户基础信息分页列表
     */
    @Override
    public PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery) {
        Page<GisEnterpriseVo> result = enterpriseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询排水户基础信息列表。
     *
     * @param bo 查询条件
     * @return 排水户基础信息列表
     */
    @Override
    public List<GisEnterpriseVo> queryList(GisEnterpriseBo bo) {
        return enterpriseMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建排水户查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisEnterprise> buildQueryWrapper(GisEnterpriseBo bo) {
        return Wrappers.lambdaQuery(GisEnterprise.class)
            .like(StringUtils.isNotBlank(bo.getEnterpriseName()), GisEnterprise::getEnterpriseName, bo.getEnterpriseName())
            .eq(StringUtils.isNotBlank(bo.getEnterpriseCode()), GisEnterprise::getEnterpriseCode, bo.getEnterpriseCode())
            .eq(StringUtils.isNotBlank(bo.getCreditCode()), GisEnterprise::getCreditCode, bo.getCreditCode())
            .eq(StringUtils.isNotBlank(bo.getIndustry()), GisEnterprise::getIndustry, bo.getIndustry())
            .eq(StringUtils.isNotBlank(bo.getEnterpriseType()), GisEnterprise::getEnterpriseType, bo.getEnterpriseType())
            .eq(bo.getDeptId() != null, GisEnterprise::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisEnterprise::getStatus, bo.getStatus())
            .orderByAsc(GisEnterprise::getEnterpriseId);
    }

    /**
     * 新增排水户基础信息。
     *
     * @param bo 排水户基础信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisEnterpriseBo bo) {
        GisEnterprise add = MapstructUtils.convert(bo, GisEnterprise.class);
        if (add != null) {
            normalizeEnterpriseType(add);
            normalizeDrainageUserLevel(add);
            add.setEnterpriseCode(GisBusinessCodeSupport.generateWhenBlank(add.getEnterpriseCode(), businessCodeService,
                GisMapBizTypeEnum.ENTERPRISE, code -> enterpriseMapper.existsByEnterpriseCode(code, null)));
        }
        validEntityBeforeSave(add);
        return enterpriseMapper.insert(add) > 0;
    }

    /**
     * 导入排水户基础信息，按排水户名称匹配后更新或新增。
     *
     * @param bo 排水户基础信息
     * @return 是否保存成功
     */
    @Override
    public Boolean importByBo(GisEnterpriseBo bo) {
        String normalizedName = StringUtils.trim(bo == null ? null : bo.getEnterpriseName());
        if (bo != null) {
            bo.setEnterpriseName(normalizedName);
        }
        GisEnterprise existing = StringUtils.isBlank(normalizedName)
            ? null : enterpriseMapper.selectByEnterpriseName(normalizedName);
        if (existing != null) {
            bo.setEnterpriseId(existing.getEnterpriseId());
            return updateByBo(bo);
        }
        return insertByBo(bo);
    }

    /**
     * 修改排水户基础信息。
     *
     * @param bo 排水户基础信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisEnterpriseBo bo) {
        GisEnterprise update = MapstructUtils.convert(bo, GisEnterprise.class);
        normalizeEnterpriseType(update);
        validEntityBeforeSave(update);
        return enterpriseMapper.updateById(update) > 0;
    }

    /**
     * 修改排水户状态。
     *
     * @param enterpriseId 排水户ID
     * @param status       状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long enterpriseId, String status) {
        GisValidationSupport.validStatus(status);
        GisEnterprise update = new GisEnterprise();
        update.setEnterpriseId(enterpriseId);
        update.setStatus(status);
        return enterpriseMapper.updateById(update) > 0;
    }

    /**
     * 导入排水户边界 GeoJSON。
     */
    @Override
    public String importBoundaryGeoJson(String fileName, InputStream inputStream) {
        if (inputStream == null) {
            String message = "GeoJSON 文件不能为空";
            auditLogService.recordImport("enterprise-geojson", fileName, 0, 0, 0,
                GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        JsonNode root;
        try {
            root = jsonMapper.readTree(inputStream);
        } catch (Exception e) {
            String message = "GeoJSON 文件解析失败：" + StringUtils.blankToDefault(e.getMessage(), "格式无效");
            auditLogService.recordImport("enterprise-geojson", fileName, 0, 0, 0,
                GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        if (root == null || !"FeatureCollection".equals(root.path("type").asString()) || !root.path("features").isArray()) {
            String message = "GeoJSON 必须是 FeatureCollection 格式";
            auditLogService.recordImport("enterprise-geojson", fileName, 0, 0, 0,
                GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        List<JsonNode> features = new ArrayList<>();
        root.path("features").forEach(features::add);
        Map<String, GisEnterpriseVo> enterpriseMap = new LinkedHashMap<>();
        for (GisEnterpriseVo enterprise : enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class))) {
            if (StringUtils.isNotBlank(enterprise.getEnterpriseName())) {
                enterpriseMap.putIfAbsent(enterprise.getEnterpriseName().trim(), enterprise);
            }
        }
        List<String> ignored = new ArrayList<>();
        Map<String, List<JsonNode>> geometriesByName = new LinkedHashMap<>();
        for (JsonNode feature : features) {
            String name = feature.path("properties").path("name").asString(null);
            String normalizedName = StringUtils.trim(name);
            JsonNode geometry = feature.path("geometry");
            if (StringUtils.isBlank(normalizedName) || geometry.isMissingNode() || geometry.isNull() || geometry.isEmpty()) {
                ignored.add(StringUtils.isBlank(normalizedName) ? "(名称为空)" : normalizedName);
                continue;
            }
            geometriesByName.computeIfAbsent(normalizedName, key -> new ArrayList<>()).add(geometry);
        }
        int successCount = 0;
        for (Map.Entry<String, List<JsonNode>> entry : geometriesByName.entrySet()) {
            String enterpriseName = entry.getKey();
            List<JsonNode> geometries = entry.getValue();
            String recordLabel = geometries.size() > 1
                ? enterpriseName + "（" + geometries.size() + "个要素）" : enterpriseName;
            GisEnterpriseVo enterprise = enterpriseMap.get(enterpriseName);
            if (enterprise == null) {
                ignored.add(recordLabel);
                continue;
            }
            try {
                GisEnterprise update = new GisEnterprise();
                update.setEnterpriseId(enterprise.getEnterpriseId());
                update.setBoundaryJson(toBoundaryJson(geometries));
                if (enterpriseMapper.updateById(update) > 0) {
                    successCount += geometries.size();
                    continue;
                }
            } catch (Exception e) {
                log.warn("更新排水户 GeoJSON 失败，enterpriseId={}", enterprise.getEnterpriseId(), e);
            }
            ignored.add(recordLabel + "（更新失败）");
        }
        int totalCount = features.size();
        int ignoredCount = totalCount - successCount;
        StringBuilder message = new StringBuilder("GeoJSON 导入完成：共 ")
            .append(totalCount).append(" 条，成功更新 ").append(successCount)
            .append(" 条，忽略 ").append(ignoredCount).append(" 条");
        if (!ignored.isEmpty()) {
            message.append("。未匹配/忽略记录：").append(String.join("、", ignored));
        }
        auditLogService.recordImport("enterprise-geojson", fileName, totalCount, successCount, ignoredCount,
            successCount > 0 ? GisImportResultStatusEnum.SUCCESS.getCode() : GisImportResultStatusEnum.FAIL.getCode(),
            toImportLogRemark(message.toString()));
        if (successCount == 0) {
            throw new ServiceException(message.toString());
        }
        return message.toString();
    }

    /**
     * 将同名排水户的多个几何合并为 GeoJSON GeometryCollection。
     */
    private String toBoundaryJson(List<JsonNode> geometries) {
        if (geometries.size() == 1) {
            return jsonMapper.writeValueAsString(geometries.getFirst());
        }
        ObjectNode geometryCollection = jsonMapper.createObjectNode();
        geometryCollection.put("type", "GeometryCollection");
        ArrayNode geometryArray = jsonMapper.createArrayNode();
        geometries.forEach(geometryArray::add);
        geometryCollection.set("geometries", geometryArray);
        return jsonMapper.writeValueAsString(geometryCollection);
    }

    /**
     * 限制导入日志备注长度，完整结果仍由接口返回给前端。
     */
    private String toImportLogRemark(String message) {
        if (message.length() <= IMPORT_LOG_REMARK_MAX_LENGTH) {
            return message;
        }
        int contentLength = IMPORT_LOG_REMARK_MAX_LENGTH - IMPORT_LOG_TRUNCATED_SUFFIX.length();
        return message.substring(0, contentLength) + IMPORT_LOG_TRUNCATED_SUFFIX;
    }

    /**
     * 保存前校验排水户基础信息。
     *
     * @param entity 排水户基础信息
     */
    private void validEntityBeforeSave(GisEnterprise entity) {
        if (entity == null) {
            throw new ServiceException("排水户信息不能为空");
        }
        if (StringUtils.isBlank(entity.getEnterpriseName())) {
            throw new ServiceException("排水户名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getEnterpriseCode())
            && enterpriseMapper.existsByEnterpriseCode(entity.getEnterpriseCode(), entity.getEnterpriseId())) {
            throw new ServiceException("排水户编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getCreditCode())
            && enterpriseMapper.existsByCreditCode(entity.getCreditCode(), entity.getEnterpriseId())) {
            throw new ServiceException("统一社会信用代码已存在");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        if (!GisEnterpriseTypeEnum.isValid(entity.getEnterpriseType())) {
            throw new ServiceException("排水户类型值不合法");
        }
        if (StringUtils.isNotBlank(entity.getDrainageUserLevel())
            && !GisDrainageUserLevelEnum.isValid(entity.getDrainageUserLevel())) {
            throw new ServiceException("排水户等级值不合法");
        }
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
    }

    /**
     * 兼容旧数据和未填写类型的新增/导入记录。
     */
    private void normalizeEnterpriseType(GisEnterprise entity) {
        if (entity != null && StringUtils.isBlank(entity.getEnterpriseType())) {
            entity.setEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode());
        }
    }

    /**
     * 规范化排水户等级，为空时默认一般排水户。
     *
     * @param entity 排水户实体
     */
    private void normalizeDrainageUserLevel(GisEnterprise entity) {
        if (entity != null && StringUtils.isBlank(entity.getDrainageUserLevel())) {
            entity.setDrainageUserLevel(GisDrainageUserLevelEnum.NORMAL.getCode());
        }
    }

    /**
     * 校验并批量删除排水户基础信息。
     *
     * @param ids     排水户ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisEnterprise> records = enterpriseMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            for (GisEnterprise record : records) {
                if (hasAssociatedData(record.getEnterpriseId())) {
                    throw new ServiceException("排水户存在关联数据，不允许删除");
                }
            }
        }
        boolean result = enterpriseMapper.deleteByIds(records.stream().map(GisEnterprise::getEnterpriseId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisEnterprise::getEnterpriseCode, businessCodeService,
                GisMapBizTypeEnum.ENTERPRISE);
        }
        return result;
    }

    /**
     * 判断排水户是否存在排口、应急池或归档资料等关联数据。
     *
     * @param enterpriseId 排水户ID
     * @return true 表示存在关联数据
     */
    private boolean hasAssociatedData(Long enterpriseId) {
        return outfallMapper.countByEnterpriseTarget(enterpriseId) > 0
            || emergencyPoolMapper.countByEnterpriseId(enterpriseId) > 0
            || archiveMapper.countByEnterpriseId(enterpriseId) > 0
            || deviceBindMapper.countEnabledByTarget(GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode(), enterpriseId) > 0;
    }
}
