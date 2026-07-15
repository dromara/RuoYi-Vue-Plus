package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.bo.GisDeviceStatusLogBo;
import org.dromara.gis.domain.vo.GisDeviceStatusLogVo;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.service.IGisDeviceStatusLogService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * GIS设备状态日志Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceStatusLogServiceImpl implements IGisDeviceStatusLogService {

    private final GisDeviceStatusLogMapper statusLogMapper;

    /**
     * 分页查询设备状态日志。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备状态日志分页列表
     */
    @Override
    public PageResult<GisDeviceStatusLogVo> queryPageList(GisDeviceStatusLogBo bo, PageQuery pageQuery) {
        Page<GisDeviceStatusLogVo> result = statusLogMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备状态日志列表。
     *
     * @param bo 查询条件
     * @return 设备状态日志列表
     */
    @Override
    public List<GisDeviceStatusLogVo> queryList(GisDeviceStatusLogBo bo) {
        return statusLogMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建设备状态日志查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceStatusLog> buildQueryWrapper(GisDeviceStatusLogBo bo) {
        GisDeviceStatusLogBo query = bo == null ? new GisDeviceStatusLogBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisDeviceStatusLog.class)
            .eq(query.getDeviceId() != null, GisDeviceStatusLog::getDeviceId, query.getDeviceId())
            .eq(StringUtils.isNotBlank(query.getBeforeStatus()), GisDeviceStatusLog::getBeforeStatus, query.getBeforeStatus())
            .eq(StringUtils.isNotBlank(query.getAfterStatus()), GisDeviceStatusLog::getAfterStatus, query.getAfterStatus())
            .ge(beginTime != null, GisDeviceStatusLog::getChangeTime, beginTime)
            .le(endTime != null, GisDeviceStatusLog::getChangeTime, endTime)
            .orderByDesc(GisDeviceStatusLog::getChangeTime)
            .orderByDesc(GisDeviceStatusLog::getStatusLogId);
    }
}
