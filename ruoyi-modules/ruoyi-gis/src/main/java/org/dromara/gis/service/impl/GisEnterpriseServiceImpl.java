package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisEnterpriseOutfallMapper;
import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS企业信息 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisEnterpriseServiceImpl implements IGisEnterpriseService {

    private static final String FEATURE_TYPE_ENTERPRISE = "enterprise";

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisEnterpriseOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisEnterpriseArchiveMapper archiveMapper;
    private final IGisSpatialFeatureService spatialFeatureService;

    @Override
    public GisEnterpriseVo queryById(Long enterpriseId) {
        return enterpriseMapper.selectVoById(enterpriseId);
    }

    @Override
    public PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisEnterprise> lqw = buildQueryWrapper(bo);
        Page<GisEnterpriseVo> result = enterpriseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisEnterpriseVo> queryList(GisEnterpriseBo bo) {
        LambdaQueryWrapper<GisEnterprise> lqw = buildQueryWrapper(bo);
        return enterpriseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisEnterprise> buildQueryWrapper(GisEnterpriseBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisEnterprise.class)
            .eqIfPresent(GisEnterprise::getDeptId, bo.getDeptId())
            .eqIfText(GisEnterprise::getEnterpriseCode, bo.getEnterpriseCode())
            .likeIfText(GisEnterprise::getEnterpriseName, bo.getEnterpriseName())
            .eqIfText(GisEnterprise::getCreditCode, bo.getCreditCode())
            .eqIfText(GisEnterprise::getIndustry, bo.getIndustry())
            .eqIfText(GisEnterprise::getRegionName, bo.getRegionName())
            .eqIfText(GisEnterprise::getStatus, bo.getStatus())
            .betweenParams(GisEnterprise::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisEnterprise::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisEnterpriseBo bo) {
        GisEnterprise enterprise = MapstructUtils.convert(bo, GisEnterprise.class);
        validEntityBeforeSave(enterprise);
        boolean flag = enterpriseMapper.insert(enterprise) > 0;
        if (flag) {
            syncSpatialFeature(enterprise);
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisEnterpriseBo bo) {
        GisEnterprise enterprise = MapstructUtils.convert(bo, GisEnterprise.class);
        validEntityBeforeSave(enterprise);
        boolean flag = enterpriseMapper.updateById(enterprise) > 0;
        if (flag) {
            syncSpatialFeature(enterprise);
        }
        return flag;
    }

    private void validEntityBeforeSave(GisEnterprise enterprise) {
        if (enterpriseMapper.existsByEnterpriseCode(enterprise.getEnterpriseCode(), enterprise.getEnterpriseId())) {
            throw new ServiceException("企业编号已存在");
        }
        if (StringUtils.isNotBlank(enterprise.getCreditCode())
            && enterpriseMapper.existsByCreditCode(enterprise.getCreditCode(), enterprise.getEnterpriseId())) {
            throw new ServiceException("统一社会信用代码已存在");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (Boolean.TRUE.equals(isValid)) {
            for (Long id : ids) {
                if (enterpriseMapper.countAssociations(id) > 0
                    || outfallMapper.countByEnterpriseId(id) > 0
                    || emergencyPoolMapper.countByEnterpriseId(id) > 0
                    || archiveMapper.countByEnterpriseId(id) > 0) {
                    throw new ServiceException("企业存在关联数据，不允许删除");
                }
            }
        }
        return enterpriseMapper.deleteByIds(ids) > 0;
    }

    private void syncSpatialFeature(GisEnterprise enterprise) {
        GisSpatialFeatureBo featureBo = new GisSpatialFeatureBo();
        featureBo.setDeptId(enterprise.getDeptId());
        featureBo.setEnterpriseId(enterprise.getEnterpriseId());
        featureBo.setFeatureType(FEATURE_TYPE_ENTERPRISE);
        featureBo.setBusinessId(enterprise.getEnterpriseId());
        featureBo.setFeatureCode(enterprise.getEnterpriseCode());
        featureBo.setFeatureName(enterprise.getEnterpriseName());
        featureBo.setAddress(enterprise.getAddress());
        featureBo.setLongitude(enterprise.getLongitude());
        featureBo.setLatitude(enterprise.getLatitude());
        featureBo.setCoordinateSystem(enterprise.getCoordinateSystem());
        featureBo.setGeometryJson(enterprise.getBoundaryJson());
        featureBo.setStatus(enterprise.getStatus());
        featureBo.setRemark(enterprise.getRemark());
        spatialFeatureService.upsertByBusiness(featureBo);
    }
}
