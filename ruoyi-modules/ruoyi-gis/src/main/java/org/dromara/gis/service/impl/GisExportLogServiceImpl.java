package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisExportLog;
import org.dromara.gis.domain.bo.GisExportLogBo;
import org.dromara.gis.domain.vo.GisExportLogVo;
import org.dromara.gis.mapper.GisExportLogMapper;
import org.dromara.gis.service.IGisExportLogService;
import org.springframework.stereotype.Service;

/**
 * GIS导出日志Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisExportLogServiceImpl implements IGisExportLogService {

    private final GisExportLogMapper exportLogMapper;

    /**
     * 分页查询导出日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导出日志分页列表
     */
    @Override
    public PageResult<GisExportLogVo> queryPageList(GisExportLogBo bo, PageQuery pageQuery) {
        Page<GisExportLogVo> result = exportLogMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 构建导出日志查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisExportLog> buildQueryWrapper(GisExportLogBo bo) {
        return Wrappers.lambdaQuery(GisExportLog.class)
            .eq(StringUtils.isNotBlank(bo.getExportType()), GisExportLog::getExportType, bo.getExportType())
            .eq(bo.getExportUserId() != null, GisExportLog::getExportUserId, bo.getExportUserId())
            .eq(StringUtils.isNotBlank(bo.getResultStatus()), GisExportLog::getResultStatus, bo.getResultStatus())
            .between(bo.getParams().get("beginTime") != null && bo.getParams().get("endTime") != null,
                GisExportLog::getExportTime, bo.getParams().get("beginTime"), bo.getParams().get("endTime"))
            .orderByDesc(GisExportLog::getExportTime);
    }
}
