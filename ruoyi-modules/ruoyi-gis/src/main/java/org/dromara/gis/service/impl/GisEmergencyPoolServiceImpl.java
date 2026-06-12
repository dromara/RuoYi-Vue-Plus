package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.service.IGisEmergencyPoolService;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS应急池 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisEmergencyPoolServiceImpl implements IGisEmergencyPoolService {

    private static final String FEATURE_TYPE_EMERGENCY_POOL = "emergency_pool";

    private final GisEmergencyPoolMapper poolMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final IGisSpatialFeatureService spatialFeatureService;

    @Override
    public GisEmergencyPoolVo queryById(Long poolId) {
        return poolMapper.selectVoById(poolId);
    }

    @Override
    public PageResult<GisEmergencyPoolVo> queryPageList(GisEmergencyPoolBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisEmergencyPool> lqw = buildQueryWrapper(bo);
        Page<GisEmergencyPoolVo> result = poolMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisEmergencyPoolVo> queryList(GisEmergencyPoolBo bo) {
        LambdaQueryWrapper<GisEmergencyPool> lqw = buildQueryWrapper(bo);
        return poolMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisEmergencyPool> buildQueryWrapper(GisEmergencyPoolBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisEmergencyPool.class)
            .eqIfPresent(GisEmergencyPool::getDeptId, bo.getDeptId())
            .eqIfPresent(GisEmergencyPool::getEnterpriseId, bo.getEnterpriseId())
            .eqIfText(GisEmergencyPool::getPoolCode, bo.getPoolCode())
            .likeIfText(GisEmergencyPool::getPoolName, bo.getPoolName())
            .eqIfText(GisEmergencyPool::getPoolType, bo.getPoolType())
            .eqIfText(GisEmergencyPool::getAvailableStatus, bo.getAvailableStatus())
            .eqIfText(GisEmergencyPool::getStatus, bo.getStatus())
            .betweenParams(GisEmergencyPool::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisEmergencyPool::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisEmergencyPoolBo bo) {
        GisEmergencyPool pool = MapstructUtils.convert(bo, GisEmergencyPool.class);
        validEntityBeforeSave(pool);
        boolean flag = poolMapper.insert(pool) > 0;
        if (flag) {
            syncSpatialFeature(pool);
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisEmergencyPoolBo bo) {
        GisEmergencyPool pool = MapstructUtils.convert(bo, GisEmergencyPool.class);
        validEntityBeforeSave(pool);
        boolean flag = poolMapper.updateById(pool) > 0;
        if (flag) {
            syncSpatialFeature(pool);
        }
        return flag;
    }

    private void validEntityBeforeSave(GisEmergencyPool pool) {
        if (poolMapper.existsByPoolCode(pool.getPoolCode(), pool.getPoolId())) {
            throw new ServiceException("应急池编号已存在");
        }
        if (pool.getEnterpriseId() != null && enterpriseMapper.selectById(pool.getEnterpriseId()) == null) {
            throw new ServiceException("所属企业不存在");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return poolMapper.deleteByIds(ids) > 0;
    }

    private void syncSpatialFeature(GisEmergencyPool pool) {
        GisSpatialFeatureBo featureBo = new GisSpatialFeatureBo();
        featureBo.setDeptId(pool.getDeptId());
        featureBo.setEnterpriseId(pool.getEnterpriseId());
        featureBo.setFeatureType(FEATURE_TYPE_EMERGENCY_POOL);
        featureBo.setBusinessId(pool.getPoolId());
        featureBo.setFeatureCode(pool.getPoolCode());
        featureBo.setFeatureName(pool.getPoolName());
        featureBo.setAddress(pool.getLocationDesc());
        featureBo.setLongitude(pool.getLongitude());
        featureBo.setLatitude(pool.getLatitude());
        featureBo.setCoordinateSystem(pool.getCoordinateSystem());
        featureBo.setStatus(pool.getStatus());
        featureBo.setRemark(pool.getRemark());
        spatialFeatureService.upsertByBusiness(featureBo);
    }
}
