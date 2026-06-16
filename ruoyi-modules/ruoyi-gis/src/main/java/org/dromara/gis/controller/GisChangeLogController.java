package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisChangeLogBo;
import org.dromara.gis.domain.vo.GisChangeLogVo;
import org.dromara.gis.service.IGisChangeLogService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS业务变更日志控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/change-log")
public class GisChangeLogController extends BaseController {

    private final IGisChangeLogService changeLogService;

    /**
     * 查询业务变更日志列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 业务变更日志分页列表
     */
    @SaCheckPermission("gis:change-log:list")
    @GetMapping("/list")
    public R<PageResult<GisChangeLogVo>> list(GisChangeLogBo bo, PageQuery pageQuery) {
        return R.ok(changeLogService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取业务变更日志详情。
     *
     * @param changeLogId 变更日志ID
     * @return 业务变更日志
     */
    @SaCheckPermission("gis:change-log:query")
    @GetMapping("/{changeLogId}")
    public R<GisChangeLogVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long changeLogId) {
        return R.ok(changeLogService.queryById(changeLogId));
    }
}
