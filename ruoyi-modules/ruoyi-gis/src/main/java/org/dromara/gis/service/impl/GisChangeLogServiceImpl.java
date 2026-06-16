package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisChangeLog;
import org.dromara.gis.domain.bo.GisChangeLogBo;
import org.dromara.gis.domain.vo.GisChangeLogVo;
import org.dromara.gis.mapper.GisChangeLogMapper;
import org.dromara.gis.service.IGisChangeLogService;
import org.springframework.stereotype.Service;

/**
 * GIS业务变更日志Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisChangeLogServiceImpl implements IGisChangeLogService {

    private final GisChangeLogMapper changeLogMapper;

    /**
     * 分页查询业务变更日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 业务变更日志分页列表
     */
    @Override
    public PageResult<GisChangeLogVo> queryPageList(GisChangeLogBo bo, PageQuery pageQuery) {
        Page<GisChangeLogVo> result = changeLogMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询业务变更日志详情。
     *
     * @param changeLogId 变更日志ID
     * @return 业务变更日志
     */
    @Override
    public GisChangeLogVo queryById(Long changeLogId) {
        return changeLogMapper.selectVoById(changeLogId);
    }

    /**
     * 构建业务变更日志查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisChangeLog> buildQueryWrapper(GisChangeLogBo bo) {
        return Wrappers.lambdaQuery(GisChangeLog.class)
            .eq(StringUtils.isNotBlank(bo.getBizType()), GisChangeLog::getBizType, bo.getBizType())
            .eq(bo.getBizId() != null, GisChangeLog::getBizId, bo.getBizId())
            .eq(StringUtils.isNotBlank(bo.getOperationType()), GisChangeLog::getOperationType, bo.getOperationType())
            .eq(bo.getOperationUserId() != null, GisChangeLog::getOperationUserId, bo.getOperationUserId())
            .between(bo.getParams().get("beginTime") != null && bo.getParams().get("endTime") != null,
                GisChangeLog::getOperationTime, bo.getParams().get("beginTime"), bo.getParams().get("endTime"))
            .orderByDesc(GisChangeLog::getOperationTime);
    }
}
