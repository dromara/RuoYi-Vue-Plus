package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.util.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDrainageUserLevelEnum;
import org.dromara.gis.enums.GisEnterpriseTypeEnum;
import org.dromara.gis.enums.GisImportResultStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisTopologyEdgeTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.gis.util.ShpFileParser;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    /**
     * SHP 导入生成的关联关系备注标记：重导时仅清理本链路生成的旧关系，保留人工维护的数据。
     */
    private static final String SHP_IMPORT_RELATION_REMARK = "SHP导入";

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisEnterpriseArchiveMapper archiveMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final GisRiverMapper riverMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisTopologyEdgeMapper topologyEdgeMapper;
    private final GisParkDeptResolver parkDeptResolver;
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
     * SHP 导入排水户：按名称匹配更新或新增，并按名称匹配重建相关河道与相关检测设备的拓扑关系。
     * <p>
     * 河道与检测设备关联统一写入 gis_topology_edge（ENTERPRISE --DRAIN_TO--> RIVER、
     * ENTERPRISE --RELATED--> MONITOR_DEVICE），与拓扑关系维护同口径。
     * 重导时仅清理备注为"SHP导入"的旧关系（含历史版本写入 gis_device_bind 的数据），人工维护的拓扑边不受影响。
     * 名称匹配不上的河道/检测点记入告警，不阻塞导入。
     * </p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importShpEnterprises(List<ShpFileParser.EnterprisePart> parts, Collection<String> warnings) {
        if (parts == null || parts.isEmpty()) {
            return 0;
        }
        long importStart = System.currentTimeMillis();
        Long defaultDeptId = parkDeptResolver.resolveCurrentParkDeptId();
        Map<String, GisEnterprise> enterpriseByName = new LinkedHashMap<>();
        for (GisEnterprise enterprise : enterpriseMapper.selectList(Wrappers.lambdaQuery(GisEnterprise.class))) {
            if (StringUtils.isNotBlank(enterprise.getEnterpriseName())) {
                enterpriseByName.putIfAbsent(enterprise.getEnterpriseName().trim(), enterprise);
            }
        }
        Map<String, Long> riverIdByName = new LinkedHashMap<>();
        for (GisRiver river : riverMapper.selectList(Wrappers.lambdaQuery(GisRiver.class))) {
            if (StringUtils.isNotBlank(river.getRiverName())) {
                riverIdByName.putIfAbsent(river.getRiverName().trim(), river.getRiverId());
            }
        }
        Map<String, Long> deviceIdByName = new LinkedHashMap<>();
        for (GisMonitorDevice device : monitorDeviceMapper.selectList(Wrappers.lambdaQuery(GisMonitorDevice.class))) {
            if (StringUtils.isNotBlank(device.getDeviceName())) {
                deviceIdByName.putIfAbsent(device.getDeviceName().trim(), device.getDeviceId());
            }
        }
        log.info("排水户SHP入库开始: 共 {} 条", parts.size());
        int imported = 0;
        for (ShpFileParser.EnterprisePart part : parts) {
            String name = part.name().trim();
            GisEnterprise existing = enterpriseByName.get(name);
            Long enterpriseId;
            if (existing == null) {
                GisEnterprise add = new GisEnterprise();
                add.setEnterpriseId(IdUtil.getSnowflakeNextId());
                add.setDeptId(defaultDeptId);
                add.setEnterpriseName(name);
                add.setEnterpriseCode(GisBusinessCodeSupport.generateWhenBlank(null, businessCodeService,
                    GisMapBizTypeEnum.ENTERPRISE, code -> enterpriseMapper.existsByEnterpriseCode(code, null)));
                add.setEnterpriseType(resolveEnterpriseTypeByStdTag(part.stdTag()));
                add.setDrainageUserLevel(GisDrainageUserLevelEnum.NORMAL.getCode());
                add.setAddress(part.address());
                add.setBoundaryJson(part.boundaryJson());
                add.setLongitude(part.longitude());
                add.setLatitude(part.latitude());
                add.setStatus(GisCommonStatusEnum.ENABLED.getCode());
                enterpriseMapper.insert(add);
                enterpriseId = add.getEnterpriseId();
                existing = add;
            } else {
                enterpriseId = existing.getEnterpriseId();
                // updateById 忽略 null 字段，SHP 中缺失的属性不会清空库内已有值
                GisEnterprise update = new GisEnterprise();
                update.setEnterpriseId(enterpriseId);
                update.setAddress(part.address());
                update.setBoundaryJson(part.boundaryJson());
                update.setLongitude(part.longitude());
                update.setLatitude(part.latitude());
                enterpriseMapper.updateById(update);
            }
            rebuildShpRelations(existing, part, riverIdByName, deviceIdByName, warnings);
            imported++;
        }
        log.info("排水户SHP入库完成: 成功 {} 条, 耗时 {}ms", imported, System.currentTimeMillis() - importStart);
        return imported;
    }

    /**
     * 重建单个排水户的 SHP 关联关系：先清理本链路生成的旧关系，再按名称匹配写入新关系。
     * <p>
     * 河道关联与检测设备关联统一走拓扑边（与拓扑关系维护同一口径）：
     * ENTERPRISE --DRAIN_TO--> RIVER、ENTERPRISE --RELATED--> MONITOR_DEVICE。
     * 同时清理历史版本写入 gis_device_bind 的旧数据。
     * </p>
     *
     * @param enterprise    排水户实体（含 enterpriseId/deptId）
     * @param part          SHP 解析要素
     * @param riverIdByName 河道名称到ID映射
     * @param deviceIdByName 检测设备名称到ID映射
     * @param warnings      告警收集
     */
    private void rebuildShpRelations(GisEnterprise enterprise, ShpFileParser.EnterprisePart part,
                                     Map<String, Long> riverIdByName, Map<String, Long> deviceIdByName,
                                     Collection<String> warnings) {
        Long enterpriseId = enterprise.getEnterpriseId();
        // 清理旧关系：仅删本链路（备注标记）生成的数据，保留人工维护的绑定与拓扑边。
        // 拓扑边用物理删除——表上唯一索引含 del_flag，逻辑删除的旧边会同键冲突
        topologyEdgeMapper.deleteBySourceAndRemark(GisMapBizTypeEnum.ENTERPRISE.getCode(), enterpriseId,
            SHP_IMPORT_RELATION_REMARK);
        // 历史版本将设备关联写入 gis_device_bind，此处一并清理（该表为物理删除）
        deviceBindMapper.delete(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getTargetType, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode())
            .eq(GisDeviceBind::getTargetId, enterpriseId)
            .eq(GisDeviceBind::getRemark, SHP_IMPORT_RELATION_REMARK));

        String relatedRiverName = part.relatedRiverName();
        if (StringUtils.isNotBlank(relatedRiverName)) {
            Long riverId = riverIdByName.get(relatedRiverName.trim());
            if (riverId == null) {
                warnings.add("排水户[" + enterprise.getEnterpriseName() + "]相关河道[" + relatedRiverName + "]未匹配，已跳过河道关联");
            } else {
                topologyEdgeMapper.insert(buildShpRelationEdge(enterprise,
                    GisMapBizTypeEnum.RIVER, riverId, GisTopologyEdgeTypeEnum.DRAIN_TO));
            }
        }
        String relatedStationName = part.relatedStationName();
        if (StringUtils.isNotBlank(relatedStationName)) {
            Long deviceId = deviceIdByName.get(relatedStationName.trim());
            if (deviceId == null) {
                warnings.add("排水户[" + enterprise.getEnterpriseName() + "]相关检测点[" + relatedStationName + "]未匹配，已跳过设备关联");
            } else {
                topologyEdgeMapper.insert(buildShpRelationEdge(enterprise,
                    GisMapBizTypeEnum.MONITOR_DEVICE, deviceId, GisTopologyEdgeTypeEnum.RELATED));
            }
        }
    }

    /**
     * 构建排水户 SHP 导入生成的拓扑边。
     *
     * @param enterprise  排水户实体
     * @param targetType  终点对象类型
     * @param targetId    终点对象ID
     * @param edgeType    关系类型
     * @return 拓扑边实体（未落库）
     */
    private GisTopologyEdge buildShpRelationEdge(GisEnterprise enterprise, GisMapBizTypeEnum targetType,
                                                 Long targetId, GisTopologyEdgeTypeEnum edgeType) {
        GisTopologyEdge edge = new GisTopologyEdge();
        edge.setEdgeId(IdUtil.getSnowflakeNextId());
        edge.setDeptId(enterprise.getDeptId());
        edge.setSourceType(GisMapBizTypeEnum.ENTERPRISE.getCode());
        edge.setSourceId(enterprise.getEnterpriseId());
        edge.setTargetType(targetType.getCode());
        edge.setTargetId(targetId);
        edge.setEdgeType(edgeType.getCode());
        edge.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        edge.setRemark(SHP_IMPORT_RELATION_REMARK);
        return edge;
    }

    /**
     * 按 SHP 标准标签推断排水户类型：小区→RESIDENTIAL，公建/政府→PUBLIC，其余（含公司企业）→COMPANY。
     *
     * @param stdTag 标准标签（如"公司企业;公司"）
     * @return 排水户类型编码
     */
    private String resolveEnterpriseTypeByStdTag(String stdTag) {
        if (StringUtils.isBlank(stdTag)) {
            return GisEnterpriseTypeEnum.COMPANY.getCode();
        }
        if (stdTag.contains("小区")) {
            return GisEnterpriseTypeEnum.RESIDENTIAL.getCode();
        }
        if (stdTag.contains("公建") || stdTag.contains("政府")) {
            return GisEnterpriseTypeEnum.PUBLIC.getCode();
        }
        return GisEnterpriseTypeEnum.COMPANY.getCode();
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
