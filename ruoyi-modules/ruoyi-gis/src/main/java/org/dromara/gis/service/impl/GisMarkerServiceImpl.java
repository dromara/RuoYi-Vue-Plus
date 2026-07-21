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
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMarkerProcessStatusEnum;
import org.dromara.gis.enums.GisMarkerTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibilityScopeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
import org.dromara.gis.service.IGisMarkerService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * GIS用户标注点Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisMarkerServiceImpl implements IGisMarkerService {

    private final GisMarkerMapper markerMapper;

    private final GisEnterpriseMapper enterpriseMapper;

    private final IGisMarkerProcessRecordService processRecordService;

    private final BusinessCodeService businessCodeService;

    private final GisRelationResponseAssembler relationResponseAssembler;


    /**
     * 查询GIS用户标注点。
     *
     * @param markerId 标注点ID
     * @return GIS用户标注点
     */
    @Override
    public GisMarkerVo queryById(Long markerId) {
        GisMarkerVo marker = markerMapper.selectVoById(markerId);
        if (!canAccessMarker(marker)) {
            return null;
        }
        relationResponseAssembler.enrichMarkers(List.of(marker));
        return marker;
    }

    /**
     * 分页查询GIS用户标注点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS用户标注点分页列表
     */
    @Override
    public PageResult<GisMarkerVo> queryPageList(GisMarkerBo bo, PageQuery pageQuery) {
        Page<GisMarkerVo> result = markerMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichMarkers(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询GIS用户标注点列表。
     *
     * @param bo 查询条件
     * @return GIS用户标注点列表
     */
    @Override
    public List<GisMarkerVo> queryList(GisMarkerBo bo) {
        List<GisMarkerVo> records = markerMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichMarkers(records);
        return records;
    }

    /**
     * 构建GIS用户标注点查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMarker> buildQueryWrapper(GisMarkerBo bo) {
        GisMarkerBo query = bo == null ? new GisMarkerBo() : bo;
        LambdaQueryWrapper<GisMarker> wrapper = Wrappers.lambdaQuery(GisMarker.class)
            .eq(StringUtils.isNotBlank(query.getMarkerCode()), GisMarker::getMarkerCode, query.getMarkerCode())
            .like(StringUtils.isNotBlank(query.getMarkerName()), GisMarker::getMarkerName, query.getMarkerName())
            .eq(StringUtils.isNotBlank(query.getMarkerType()), GisMarker::getMarkerType, query.getMarkerType())
            .eq(StringUtils.isNotBlank(query.getProcessStatus()), GisMarker::getProcessStatus, query.getProcessStatus())
            .eq(StringUtils.isNotBlank(query.getVisibilityScope()), GisMarker::getVisibilityScope, query.getVisibilityScope())
            .eq(query.getDeptId() != null, GisMarker::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMarker::getEnterpriseId, query.getEnterpriseId())
            .eq(query.getCreateUserId() != null, GisMarker::getCreateUserId, query.getCreateUserId())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisMarker::getStatus, query.getStatus())
            .orderByDesc(GisMarker::getMarkerTime)
            .orderByDesc(GisMarker::getMarkerId);
        return appendMarkerVisibility(wrapper);
    }

    /**
     * 新增GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisMarkerBo bo) {
        GisMarker add = MapstructUtils.convert(bo, GisMarker.class);
        fillDefaultsBeforeInsert(add);
        validEntityBeforeSave(add);
        boolean result = markerMapper.insert(add) > 0;
        if (result && bo != null) {
            bo.setMarkerId(add.getMarkerId());
        }
        return result;
    }

    /**
     * 修改GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisMarkerBo bo) {
        ensureMarkerAccessible(bo == null ? null : bo.getMarkerId());
        GisMarker update = MapstructUtils.convert(bo, GisMarker.class);
        if (update != null) {
            update.setProcessStatus(null);
        }
        validEntityBeforeSave(update);
        return markerMapper.updateById(update) > 0;
    }

    /**
     * 修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateStatus(Long markerId, String processStatus) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        validProcessStatus(processStatus);
        GisMarkerProcessRecordBo bo = new GisMarkerProcessRecordBo();
        bo.setMarkerId(markerId);
        bo.setAfterStatus(processStatus);
        bo.setProcessContent("更新标注处理状态");
        bo.setProcessResult("状态更新为" + GisMarkerProcessStatusEnum.getInfoByCode(processStatus));
        return insertProcessRecord(bo);
    }

    /**
     * 查询标注点处理记录列表。
     *
     * @param markerId 标注点ID
     * @return 标注点处理记录列表
     */
    @Override
    public List<GisMarkerProcessRecordVo> queryProcessRecords(Long markerId) {
        ensureMarkerAccessible(markerId);
        return processRecordService.queryListByMarkerId(markerId);
    }

    /**
     * 新增标注点处理记录并同步标注处理状态。
     *
     * @param bo 标注处理记录
     * @return 是否新增成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertProcessRecord(GisMarkerProcessRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("处理记录不能为空");
        }
        validProcessStatus(bo.getAfterStatus());
        GisMarkerVo marker = ensureMarkerAccessible(bo.getMarkerId());
        bo.setBeforeStatus(marker.getProcessStatus());
        Boolean saved = processRecordService.insertByBo(bo);
        if (!Boolean.TRUE.equals(saved)) {
            throw new ServiceException("处理记录保存失败");
        }
        Boolean updated = updateStatusDirect(bo.getMarkerId(), bo.getAfterStatus());
        if (!Boolean.TRUE.equals(updated)) {
            throw new ServiceException("标注处理状态更新失败");
        }
        return true;
    }

    /**
     * 直接修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatusDirect(Long markerId, String processStatus) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        ensureMarkerAccessible(markerId);
        validProcessStatus(processStatus);
        GisMarker update = new GisMarker();
        update.setMarkerId(markerId);
        update.setProcessStatus(processStatus);
        return markerMapper.updateById(update) > 0;
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity GIS用户标注点
     */
    private void fillDefaultsBeforeInsert(GisMarker entity) {
        if (entity == null) {
            return;
        }
        entity.setMarkerCode(GisBusinessCodeSupport.generateWhenBlank(entity.getMarkerCode(), businessCodeService,
            GisMapBizTypeEnum.MARKER, code -> markerMapper.existsByMarkerCode(code, null)));
        if (StringUtils.isBlank(entity.getProcessStatus())) {
            entity.setProcessStatus(GisMarkerProcessStatusEnum.PENDING.getCode());
        }
        if (entity.getMarkerTime() == null) {
            entity.setMarkerTime(LocalDateTime.now());
        }
        if (entity.getCreateUserId() == null) {
            entity.setCreateUserId(currentUserId());
        }
        if (entity.getDeptId() == null) {
            entity.setDeptId(currentDeptId());
        }
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        }
    }

    /**
     * 保存前校验GIS用户标注点。
     *
     * @param entity GIS用户标注点
     */
    private void validEntityBeforeSave(GisMarker entity) {
        if (entity == null) {
            throw new ServiceException("标注点不能为空");
        }
        if (StringUtils.isBlank(entity.getMarkerName())) {
            throw new ServiceException("标注名称不能为空");
        }
        validMarkerType(entity.getMarkerType());
        validVisibilityScope(entity.getVisibilityScope());
        if (StringUtils.isNotBlank(entity.getProcessStatus())) {
            validProcessStatus(entity.getProcessStatus());
        }
        validMarkerCoordinate(entity.getLongitude(), entity.getLatitude());
        if (StringUtils.isNotBlank(entity.getMarkerCode()) && markerMapper.existsByMarkerCode(entity.getMarkerCode(), entity.getMarkerId())) {
            throw new ServiceException("标注编号已存在");
        }
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 校验标注类型。
     *
     * @param markerType 标注类型
     */
    private void validMarkerType(String markerType) {
        if (StringUtils.isBlank(markerType) || !GisMarkerTypeEnum.isValid(markerType)) {
            throw new ServiceException("标注类型不正确");
        }
    }

    /**
     * 校验处理状态。
     *
     * @param processStatus 处理状态
     */
    private void validProcessStatus(String processStatus) {
        if (StringUtils.isBlank(processStatus) || !GisMarkerProcessStatusEnum.isValid(processStatus)) {
            throw new ServiceException("处理状态不正确");
        }
    }

    /**
     * 校验可见范围。
     *
     * @param visibilityScope 可见范围
     */
    private void validVisibilityScope(String visibilityScope) {
        if (StringUtils.isBlank(visibilityScope) || !GisMarkerVisibilityScopeEnum.isValid(visibilityScope)) {
            throw new ServiceException("可见范围不正确");
        }
    }

    /**
     * 校验标注点坐标。
     *
     * @param longitude 经度
     * @param latitude  纬度
     */
    private void validMarkerCoordinate(Double longitude, Double latitude) {
        if (longitude == null || latitude == null || longitude < -180D || longitude > 180D || latitude < -90D || latitude > 90D) {
            throw new ServiceException("标注坐标不正确");
        }
    }

    /**
     * 校验并批量删除GIS用户标注点。
     *
     * @param ids     标注点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids != null && Boolean.TRUE.equals(isValid)) {
            ids.forEach(this::ensureMarkerAccessible);
        }
        List<GisMarker> records = markerMapper.selectByIds(ids);
        boolean result = markerMapper.deleteByIds(records.stream().map(GisMarker::getMarkerId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisMarker::getMarkerCode, businessCodeService,
                GisMapBizTypeEnum.MARKER);
        }
        return result;
    }

    /**
     * 追加标注点可见范围过滤。
     *
     * @param wrapper 查询包装器
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMarker> appendMarkerVisibility(LambdaQueryWrapper<GisMarker> wrapper) {
        if (LoginHelper.isSuperAdmin()) {
            return wrapper;
        }
        Long userId = currentUserId();
        Long deptId = currentDeptId();
        List<Long> enterpriseIds = currentEnterpriseIds(deptId);
        return wrapper.and(item -> {
            item.eq(GisMarker::getVisibilityScope, GisMarkerVisibilityScopeEnum.PUBLIC.getCode())
                .or()
                .eq(userId != null, GisMarker::getCreateUserId, userId);
            if (deptId != null) {
                item.or().eq(GisMarker::getVisibilityScope, GisMarkerVisibilityScopeEnum.PARK.getCode());
            }
            if (!enterpriseIds.isEmpty()) {
                item.or(group -> group
                    .eq(GisMarker::getVisibilityScope, GisMarkerVisibilityScopeEnum.ENTERPRISE.getCode())
                    .in(GisMarker::getEnterpriseId, enterpriseIds));
            }
        });
    }

    /**
     * 判断当前用户是否可访问标注点。
     *
     * @param marker 标注点
     * @return true 表示可访问
     */
    private boolean canAccessMarker(GisMarkerVo marker) {
        if (marker == null) {
            return false;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        String scope = marker.getVisibilityScope();
        if (GisMarkerVisibilityScopeEnum.PUBLIC.getCode().equals(scope)) {
            return true;
        }
        Long userId = currentUserId();
        if (userId.equals(marker.getCreateUserId())) {
            return true;
        }
        if (GisMarkerVisibilityScopeEnum.PARK.getCode().equals(scope) && currentDeptId() != null) {
            return true;
        }
        return GisMarkerVisibilityScopeEnum.ENTERPRISE.getCode().equals(scope)
            && marker.getEnterpriseId() != null
            && currentEnterpriseIds(currentDeptId()).contains(marker.getEnterpriseId());
    }

    /**
     * 校验标注点可访问。
     *
     * @param markerId 标注点ID
     * @return 标注点
     */
    private GisMarkerVo ensureMarkerAccessible(Long markerId) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        GisMarkerVo marker = queryById(markerId);
        if (marker == null) {
            throw new ServiceException("标注点不存在或无权访问");
        }
        return marker;
    }

    /**
     * 获取当前用户ID。
     *
     * @return 当前用户ID
     */
    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        return userId == null ? 0L : userId;
    }

    /**
     * 获取当前用户部门ID。
     *
     * @return 当前用户部门ID
     */
    private Long currentDeptId() {
        return LoginHelper.getDeptId();
    }

    /**
     * 查询当前用户部门对应企业ID。
     *
     * @param deptId 当前用户部门ID
     * @return 企业ID列表
     */
    private List<Long> currentEnterpriseIds(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        return enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(GisEnterprise::getDeptId, deptId))
            .stream()
            .map(item -> item.getEnterpriseId())
            .filter(item -> item != null)
            .toList();
    }
}
