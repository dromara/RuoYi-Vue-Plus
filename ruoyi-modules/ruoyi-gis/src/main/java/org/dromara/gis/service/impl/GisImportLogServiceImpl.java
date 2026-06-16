package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisImportLog;
import org.dromara.gis.domain.bo.GisImportLogBo;
import org.dromara.gis.domain.vo.GisImportLogVo;
import org.dromara.gis.mapper.GisImportLogMapper;
import org.dromara.gis.service.IGisImportLogService;
import org.springframework.stereotype.Service;

/**
 * GIS导入日志Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisImportLogServiceImpl implements IGisImportLogService {

    private final GisImportLogMapper importLogMapper;

    /**
     * 分页查询导入日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导入日志分页列表
     */
    @Override
    public PageResult<GisImportLogVo> queryPageList(GisImportLogBo bo, PageQuery pageQuery) {
        Page<GisImportLogVo> result = importLogMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 构建导入日志查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisImportLog> buildQueryWrapper(GisImportLogBo bo) {
        return Wrappers.lambdaQuery(GisImportLog.class)
            .eq(StringUtils.isNotBlank(bo.getImportType()), GisImportLog::getImportType, bo.getImportType())
            .like(StringUtils.isNotBlank(bo.getFileName()), GisImportLog::getFileName, bo.getFileName())
            .eq(bo.getImportUserId() != null, GisImportLog::getImportUserId, bo.getImportUserId())
            .eq(StringUtils.isNotBlank(bo.getResultStatus()), GisImportLog::getResultStatus, bo.getResultStatus())
            .between(bo.getParams().get("beginTime") != null && bo.getParams().get("endTime") != null,
                GisImportLog::getImportTime, bo.getParams().get("beginTime"), bo.getParams().get("endTime"))
            .orderByDesc(GisImportLog::getImportTime);
    }
}
