package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisEnterpriseOutfall;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisEnterpriseOutfallMapper;
import org.dromara.gis.service.IGisEnterpriseOutfallService;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS企业排口 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisEnterpriseOutfallServiceImpl implements IGisEnterpriseOutfallService {

    private static final String FEATURE_TYPE_OUTFALL = "outfall";

    private final GisEnterpriseOutfallMapper outfallMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final IGisSpatialFeatureService spatialFeatureService;

    @Override
    public GisEnterpriseOutfallVo queryById(Long outfallId) {
        return outfallMapper.selectVoById(outfallId);
    }

    @Override
    public PageResult<GisEnterpriseOutfallVo> queryPageList(GisEnterpriseOutfallBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisEnterpriseOutfall> lqw = buildQueryWrapper(bo);
        Page<GisEnterpriseOutfallVo> result = outfallMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisEnterpriseOutfallVo> queryList(GisEnterpriseOutfallBo bo) {
        LambdaQueryWrapper<GisEnterpriseOutfall> lqw = buildQueryWrapper(bo);
        return outfallMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisEnterpriseOutfall> buildQueryWrapper(GisEnterpriseOutfallBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisEnterpriseOutfall.class)
            .eqIfPresent(GisEnterpriseOutfall::getDeptId, bo.getDeptId())
            .eqIfPresent(GisEnterpriseOutfall::getEnterpriseId, bo.getEnterpriseId())
            .eqIfText(GisEnterpriseOutfall::getOutfallCode, bo.getOutfallCode())
            .likeIfText(GisEnterpriseOutfall::getOutfallName, bo.getOutfallName())
            .eqIfText(GisEnterpriseOutfall::getOutfallType, bo.getOutfallType())
            .eqIfText(GisEnterpriseOutfall::getDischargeType, bo.getDischargeType())
            .eqIfText(GisEnterpriseOutfall::getStatus, bo.getStatus())
            .betweenParams(GisEnterpriseOutfall::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisEnterpriseOutfall::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisEnterpriseOutfallBo bo) {
        GisEnterpriseOutfall outfall = MapstructUtils.convert(bo, GisEnterpriseOutfall.class);
        validEntityBeforeSave(outfall);
        boolean flag = outfallMapper.insert(outfall) > 0;
        if (flag) {
            syncSpatialFeature(outfall);
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisEnterpriseOutfallBo bo) {
        GisEnterpriseOutfall outfall = MapstructUtils.convert(bo, GisEnterpriseOutfall.class);
        validEntityBeforeSave(outfall);
        boolean flag = outfallMapper.updateById(outfall) > 0;
        if (flag) {
            syncSpatialFeature(outfall);
        }
        return flag;
    }

    private void validEntityBeforeSave(GisEnterpriseOutfall outfall) {
        if (outfallMapper.existsByOutfallCode(outfall.getOutfallCode(), outfall.getOutfallId())) {
            throw new ServiceException("排口编号已存在");
        }
        if (enterpriseMapper.selectById(outfall.getEnterpriseId()) == null) {
            throw new ServiceException("所属企业不存在");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return outfallMapper.deleteByIds(ids) > 0;
    }

    private void syncSpatialFeature(GisEnterpriseOutfall outfall) {
        GisSpatialFeatureBo featureBo = new GisSpatialFeatureBo();
        featureBo.setDeptId(outfall.getDeptId());
        featureBo.setEnterpriseId(outfall.getEnterpriseId());
        featureBo.setFeatureType(FEATURE_TYPE_OUTFALL);
        featureBo.setBusinessId(outfall.getOutfallId());
        featureBo.setFeatureCode(outfall.getOutfallCode());
        featureBo.setFeatureName(outfall.getOutfallName());
        featureBo.setLongitude(outfall.getLongitude());
        featureBo.setLatitude(outfall.getLatitude());
        featureBo.setCoordinateSystem(outfall.getCoordinateSystem());
        featureBo.setStatus(outfall.getStatus());
        featureBo.setRemark(outfall.getRemark());
        spatialFeatureService.upsertByBusiness(featureBo);
    }
}
