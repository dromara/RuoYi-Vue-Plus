package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisExportLogBo;
import org.dromara.gis.domain.vo.GisExportLogVo;
import org.dromara.gis.service.IGisExportLogService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS导出日志控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/export-log")
public class GisExportLogController extends BaseController {

    private final IGisExportLogService exportLogService;

    /**
     * 查询导出日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导出日志分页列表
     */
    @SaCheckPermission("gis:export-log:list")
    @GetMapping("/list")
    public R<PageResult<GisExportLogVo>> list(GisExportLogBo bo, PageQuery pageQuery) {
        return R.ok(exportLogService.queryPageList(bo, pageQuery));
    }
}
