package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * GIS最新监测数据Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDataLatestServiceImpl implements IGisMonitorDataLatestService {

    private final GisMonitorDataLatestMapper latestMapper;

    /**
     * 分页查询最新监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 最新监测数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataLatestVo> queryPageList(GisMonitorDataLatestBo bo, PageQuery pageQuery) {
        Page<GisMonitorDataLatestVo> result = latestMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询最新监测数据列表。
     *
     * @param bo 查询条件
     * @return 最新监测数据列表
     */
    @Override
    public List<GisMonitorDataLatestVo> queryList(GisMonitorDataLatestBo bo) {
        return latestMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建最新监测数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMonitorDataLatest> buildQueryWrapper(GisMonitorDataLatestBo bo) {
        GisMonitorDataLatestBo query = bo == null ? new GisMonitorDataLatestBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(query.getDeviceId() != null, GisMonitorDataLatest::getDeviceId, query.getDeviceId())
            .eq(query.getDeptId() != null, GisMonitorDataLatest::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMonitorDataLatest::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisMonitorDataLatest::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisMonitorDataLatest::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getMetricCode()), GisMonitorDataLatest::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getDataStatus()), GisMonitorDataLatest::getDataStatus, query.getDataStatus())
            .ge(beginTime != null, GisMonitorDataLatest::getCollectTime, beginTime)
            .le(endTime != null, GisMonitorDataLatest::getCollectTime, endTime)
            .orderByDesc(GisMonitorDataLatest::getCollectTime)
            .orderByDesc(GisMonitorDataLatest::getLatestId);
    }
}
