package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.bo.GisUserMarkerBo;
import org.dromara.gis.domain.vo.GisUserMarkerVo;
import org.dromara.gis.enums.GisFeatureTypeEnum;
import org.dromara.gis.enums.GisMarkerStatusEnum;
import org.dromara.gis.enums.GisMarkerTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibleScopeEnum;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.mapper.GisMarkerHandleMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.dromara.gis.service.IGisUserMarkerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS用户标注 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisUserMarkerServiceImpl implements IGisUserMarkerService {

    private final GisUserMarkerMapper markerMapper;
    private final GisMarkerAttachmentMapper attachmentMapper;
    private final GisMarkerHandleMapper handleMapper;
    private final IGisSpatialFeatureService spatialFeatureService;

    @Override
    public GisUserMarkerVo queryById(Long markerId) {
        return markerMapper.selectVoById(markerId);
    }

    @Override
    public PageResult<GisUserMarkerVo> queryPageList(GisUserMarkerBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisUserMarker> lqw = buildQueryWrapper(bo);
        Page<GisUserMarkerVo> result = markerMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisUserMarkerVo> queryList(GisUserMarkerBo bo) {
        LambdaQueryWrapper<GisUserMarker> lqw = buildQueryWrapper(bo);
        return markerMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisUserMarker> buildQueryWrapper(GisUserMarkerBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisUserMarker.class)
            .eqIfPresent(GisUserMarker::getDeptId, bo.getDeptId())
            .eqIfPresent(GisUserMarker::getEnterpriseId, bo.getEnterpriseId())
            .eqIfText(GisUserMarker::getMarkerCode, bo.getMarkerCode())
            .likeIfText(GisUserMarker::getMarkerName, bo.getMarkerName())
            .eqIfText(GisUserMarker::getMarkerType, bo.getMarkerType())
            .eqIfText(GisUserMarker::getVisibleScope, bo.getVisibleScope())
            .eqIfText(GisUserMarker::getStatus, bo.getStatus())
            .betweenParams(GisUserMarker::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisUserMarker::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisUserMarkerBo bo) {
        GisUserMarker marker = MapstructUtils.convert(bo, GisUserMarker.class);
        validEntityBeforeSave(marker);
        boolean flag = markerMapper.insert(marker) > 0;
        if (flag) {
            syncSpatialFeature(marker);
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisUserMarkerBo bo) {
        GisUserMarker marker = MapstructUtils.convert(bo, GisUserMarker.class);
        validEntityBeforeSave(marker);
        boolean flag = markerMapper.updateById(marker) > 0;
        if (flag) {
            syncSpatialFeature(marker);
        }
        return flag;
    }

    private void validEntityBeforeSave(GisUserMarker marker) {
        validateCoordinate(marker.getLongitude(), marker.getLatitude());
        if (markerMapper.existsByMarkerCode(marker.getMarkerCode(), marker.getMarkerId())) {
            throw new ServiceException("标注编号已存在");
        }
        if (!containsMarkerType(marker.getMarkerType())) {
            throw new ServiceException("标注类型不合法");
        }
        if (!containsMarkerStatus(marker.getStatus())) {
            throw new ServiceException("标注状态不合法");
        }
        if (!containsVisibleScope(marker.getVisibleScope())) {
            throw new ServiceException("可见范围不合法");
        }
    }

    private void validateCoordinate(Double longitude, Double latitude) {
        if (longitude == null || longitude < -180D || longitude > 180D) {
            throw new ServiceException("经度范围必须在-180到180之间");
        }
        if (latitude == null || latitude < -90D || latitude > 90D) {
            throw new ServiceException("纬度范围必须在-90到90之间");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        attachmentMapper.deleteByMarkerIds(ids);
        handleMapper.deleteByMarkerIds(ids);
        return markerMapper.deleteByIds(ids) > 0;
    }

    private void syncSpatialFeature(GisUserMarker marker) {
        GisSpatialFeatureBo featureBo = new GisSpatialFeatureBo();
        featureBo.setDeptId(marker.getDeptId());
        featureBo.setEnterpriseId(marker.getEnterpriseId());
        featureBo.setFeatureType(GisFeatureTypeEnum.USER_ANNOTATION.getCode());
        featureBo.setBusinessId(marker.getMarkerId());
        featureBo.setFeatureCode(marker.getMarkerCode());
        featureBo.setFeatureName(marker.getMarkerName());
        featureBo.setAddress(marker.getLocationDesc());
        featureBo.setLongitude(marker.getLongitude());
        featureBo.setLatitude(marker.getLatitude());
        featureBo.setCoordinateSystem(marker.getCoordinateSystem());
        featureBo.setStatus(marker.getStatus());
        featureBo.setRemark(marker.getRemark());
        spatialFeatureService.upsertByBusiness(featureBo);
    }

    private boolean containsMarkerType(String code) {
        return Arrays.stream(GisMarkerTypeEnum.values()).anyMatch(value -> value.getCode().equals(code));
    }

    private boolean containsMarkerStatus(String code) {
        return Arrays.stream(GisMarkerStatusEnum.values()).anyMatch(value -> value.getCode().equals(code));
    }

    private boolean containsVisibleScope(String code) {
        return Arrays.stream(GisMarkerVisibleScopeEnum.values()).anyMatch(value -> value.getCode().equals(code));
    }
}
