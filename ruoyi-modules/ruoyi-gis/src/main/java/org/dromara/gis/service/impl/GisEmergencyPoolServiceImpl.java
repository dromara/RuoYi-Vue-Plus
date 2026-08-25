package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.enums.GisEmergencyPoolAvailableStatusEnum;
import org.dromara.gis.enums.GisEmergencyPoolOwnerTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.service.IGisEmergencyPoolService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 应急池信息Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisEmergencyPoolServiceImpl implements IGisEmergencyPoolService {

    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final BusinessCodeService businessCodeService;

    /**
     * 查询应急池信息。
     *
     * @param poolId 应急池ID
     * @return 应急池信息
     */
    @Override
    public GisEmergencyPoolVo queryById(Long poolId) {
        GisEmergencyPoolVo vo = emergencyPoolMapper.selectVoById(poolId);
        relationResponseAssembler.enrichEmergencyPools(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询应急池信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 应急池信息分页列表
     */
    @Override
    public PageResult<GisEmergencyPoolVo> queryPageList(GisEmergencyPoolBo bo, PageQuery pageQuery) {
        Page<GisEmergencyPoolVo> result = emergencyPoolMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichEmergencyPools(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询应急池信息列表。
     *
     * @param bo 查询条件
     * @return 应急池信息列表
     */
    @Override
    public List<GisEmergencyPoolVo> queryList(GisEmergencyPoolBo bo) {
        List<GisEmergencyPoolVo> records = emergencyPoolMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichEmergencyPools(records);
        return records;
    }

    /**
     * 构建应急池查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisEmergencyPool> buildQueryWrapper(GisEmergencyPoolBo bo) {
        return Wrappers.lambdaQuery(GisEmergencyPool.class)
            .like(StringUtils.isNotBlank(bo.getPoolName()), GisEmergencyPool::getPoolName, bo.getPoolName())
            .eq(StringUtils.isNotBlank(bo.getPoolCode()), GisEmergencyPool::getPoolCode, bo.getPoolCode())
            .eq(StringUtils.isNotBlank(bo.getPoolOwnerType()), GisEmergencyPool::getPoolOwnerType, bo.getPoolOwnerType())
            .eq(bo.getEnterpriseId() != null, GisEmergencyPool::getEnterpriseId, bo.getEnterpriseId())
            .in(bo.getEnterpriseId() == null && bo.getEnterpriseIds() != null && !bo.getEnterpriseIds().isEmpty(),
                GisEmergencyPool::getEnterpriseId, bo.getEnterpriseIds())
            .eq(bo.getDeptId() != null, GisEmergencyPool::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getAvailableStatus()), GisEmergencyPool::getAvailableStatus, bo.getAvailableStatus())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisEmergencyPool::getStatus, bo.getStatus())
            .orderByAsc(GisEmergencyPool::getPoolId);
    }

    /**
     * 新增应急池信息。
     *
     * @param bo 应急池信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisEmergencyPoolBo bo) {
        GisEmergencyPool add = MapstructUtils.convert(bo, GisEmergencyPool.class);
        if (add != null) {
            add.setPoolCode(GisBusinessCodeSupport.generateWhenBlank(add.getPoolCode(), businessCodeService,
                GisMapBizTypeEnum.EMERGENCY_POOL, code -> emergencyPoolMapper.existsByPoolCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = emergencyPoolMapper.insert(add) > 0;
        if (flag) {
            bo.setPoolId(add.getPoolId());
        }
        return flag;
    }

    /**
     * 修改应急池信息。
     *
     * @param bo 应急池信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisEmergencyPoolBo bo) {
        GisEmergencyPool update = MapstructUtils.convert(bo, GisEmergencyPool.class);
        validEntityBeforeSave(update);
        return emergencyPoolMapper.updateById(update) > 0;
    }

    /**
     * 修改应急池状态。
     *
     * @param poolId 应急池ID
     * @param status 状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long poolId, String status) {
        GisValidationSupport.validStatus(status);
        GisEmergencyPool update = new GisEmergencyPool();
        update.setPoolId(poolId);
        update.setStatus(status);
        return emergencyPoolMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验应急池信息。
     *
     * @param entity 应急池信息
     */
    private void validEntityBeforeSave(GisEmergencyPool entity) {
        if (entity == null) {
            throw new ServiceException("应急池信息不能为空");
        }
        if (StringUtils.isBlank(entity.getPoolName())) {
            throw new ServiceException("应急池名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getPoolCode())
            && emergencyPoolMapper.existsByPoolCode(entity.getPoolCode(), entity.getPoolId())) {
            throw new ServiceException("应急池编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getPoolOwnerType()) && !GisEmergencyPoolOwnerTypeEnum.isValid(entity.getPoolOwnerType())) {
            throw new ServiceException("应急池归属类型不合法");
        }
        if (GisEmergencyPoolOwnerTypeEnum.ENTERPRISE.getCode().equals(entity.getPoolOwnerType()) && entity.getEnterpriseId() == null) {
            throw new ServiceException("排水户应急池必须关联排水户");
        }
        if (StringUtils.isNotBlank(entity.getAvailableStatus()) && !GisEmergencyPoolAvailableStatusEnum.isValid(entity.getAvailableStatus())) {
            throw new ServiceException("应急池可用状态不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
        GisValidationSupport.validNonNegative(entity.getTotalCapacity(), "总容量");
        GisValidationSupport.validNonNegative(entity.getAvailableCapacity(), "可用容量");
        GisValidationSupport.validNonNegative(entity.getCurrentLevel(), "当前液位");
    }

    /**
     * 校验并批量删除应急池信息。
     *
     * @param ids     应急池ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisEmergencyPool> records = emergencyPoolMapper.selectByIds(ids);
        boolean result = emergencyPoolMapper.deleteByIds(records.stream().map(GisEmergencyPool::getPoolId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisEmergencyPool::getPoolCode, businessCodeService,
                GisMapBizTypeEnum.EMERGENCY_POOL);
        }
        return result;
    }
}
