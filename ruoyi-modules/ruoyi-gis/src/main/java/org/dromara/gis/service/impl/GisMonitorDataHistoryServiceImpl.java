package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * GIS历史监测数据Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDataHistoryServiceImpl implements IGisMonitorDataHistoryService {

    private final GisMonitorDataHistoryMapper historyMapper;

    /**
     * 分页查询历史监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataHistoryVo> queryPageList(GisMonitorDataHistoryBo bo, PageQuery pageQuery) {
        Page<GisMonitorDataHistoryVo> result = historyMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询历史监测数据列表。
     *
     * @param bo 查询条件
     * @return 历史监测数据列表
     */
    @Override
    public List<GisMonitorDataHistoryVo> queryList(GisMonitorDataHistoryBo bo) {
        return historyMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建历史监测数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMonitorDataHistory> buildQueryWrapper(GisMonitorDataHistoryBo bo) {
        GisMonitorDataHistoryBo query = bo == null ? new GisMonitorDataHistoryBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(query.getDeviceId() != null, GisMonitorDataHistory::getDeviceId, query.getDeviceId())
            .eq(query.getDeptId() != null, GisMonitorDataHistory::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMonitorDataHistory::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisMonitorDataHistory::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisMonitorDataHistory::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getMetricCode()), GisMonitorDataHistory::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getDataStatus()), GisMonitorDataHistory::getDataStatus, query.getDataStatus())
            .eq(StringUtils.isNotBlank(query.getSourceType()), GisMonitorDataHistory::getSourceType, query.getSourceType())
            .ge(beginTime != null, GisMonitorDataHistory::getCollectTime, beginTime)
            .le(endTime != null, GisMonitorDataHistory::getCollectTime, endTime)
            .orderByDesc(GisMonitorDataHistory::getCollectTime)
            .orderByDesc(GisMonitorDataHistory::getHistoryId);
    }
}
