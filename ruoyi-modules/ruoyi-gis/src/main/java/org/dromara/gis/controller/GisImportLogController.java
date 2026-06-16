package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisImportLogBo;
import org.dromara.gis.domain.vo.GisImportLogVo;
import org.dromara.gis.service.IGisImportLogService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS导入日志控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/import-log")
public class GisImportLogController extends BaseController {

    private final IGisImportLogService importLogService;

    /**
     * 查询导入日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 导入日志分页列表
     */
    @SaCheckPermission("gis:import-log:list")
    @GetMapping("/list")
    public R<PageResult<GisImportLogVo>> list(GisImportLogBo bo, PageQuery pageQuery) {
        return R.ok(importLogService.queryPageList(bo, pageQuery));
    }
}
