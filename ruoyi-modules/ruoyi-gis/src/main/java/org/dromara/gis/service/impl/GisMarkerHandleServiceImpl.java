package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisMarkerHandle;
import org.dromara.gis.domain.GisUserMarker;
import org.dromara.gis.domain.bo.GisMarkerHandleBo;
import org.dromara.gis.domain.vo.GisMarkerHandleVo;
import org.dromara.gis.enums.GisMarkerStatusEnum;
import org.dromara.gis.mapper.GisMarkerHandleMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.dromara.gis.service.IGisMarkerHandleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS标注处理记录 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMarkerHandleServiceImpl implements IGisMarkerHandleService {

    private final GisMarkerHandleMapper handleMapper;
    private final GisUserMarkerMapper markerMapper;

    @Override
    public GisMarkerHandleVo queryById(Long handleId) {
        return handleMapper.selectVoById(handleId);
    }

    @Override
    public List<GisMarkerHandleVo> queryList(GisMarkerHandleBo bo) {
        LambdaQueryWrapper<GisMarkerHandle> lqw = buildQueryWrapper(bo);
        return handleMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisMarkerHandle> buildQueryWrapper(GisMarkerHandleBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisMarkerHandle.class)
            .eqIfPresent(GisMarkerHandle::getMarkerId, bo.getMarkerId())
            .eqIfText(GisMarkerHandle::getHandleStatus, bo.getHandleStatus())
            .eqIfPresent(GisMarkerHandle::getHandlerId, bo.getHandlerId())
            .eqIfText(GisMarkerHandle::getStatus, bo.getStatus())
            .betweenParams(GisMarkerHandle::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisMarkerHandle::getHandleTime)
            .orderByDesc(GisMarkerHandle::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisMarkerHandleBo bo) {
        GisMarkerHandle handle = MapstructUtils.convert(bo, GisMarkerHandle.class);
        validEntityBeforeSave(handle);
        boolean flag = handleMapper.insert(handle) > 0;
        if (flag) {
            GisUserMarker marker = new GisUserMarker();
            marker.setMarkerId(handle.getMarkerId());
            marker.setStatus(handle.getHandleStatus());
            markerMapper.updateById(marker);
        }
        return flag;
    }

    private void validEntityBeforeSave(GisMarkerHandle handle) {
        if (markerMapper.selectById(handle.getMarkerId()) == null) {
            throw new ServiceException("标注不存在");
        }
        if (!containsMarkerStatus(handle.getHandleStatus())) {
            throw new ServiceException("处理状态不合法");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return handleMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean deleteByMarkerIds(Collection<Long> markerIds) {
        return handleMapper.deleteByMarkerIds(markerIds) >= 0;
    }

    private boolean containsMarkerStatus(String code) {
        return Arrays.stream(GisMarkerStatusEnum.values()).anyMatch(value -> value.getCode().equals(code));
    }
}
