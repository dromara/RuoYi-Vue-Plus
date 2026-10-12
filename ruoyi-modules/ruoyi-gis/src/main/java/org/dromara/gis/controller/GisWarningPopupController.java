package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisWarningPopupBo;
import org.dromara.gis.domain.vo.GisWarningPopupVo;
import org.dromara.gis.domain.vo.GisWarningPopupRecordVo;
import org.dromara.gis.service.IGisWarningPopupService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 报警提示窗控制器。
 *
 * <p>提供活动提示窗查询（供大屏/地图）、分页查询、详情与业务确认。</p>
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/warning-popup")
public class GisWarningPopupController extends BaseController {

    private final IGisWarningPopupService popupService;

    /**
     * 查询全部活动提示窗。
     *
     * @return 活动提示窗列表
     */
    @SaCheckPermission("gis:warningPopup:list")
    @GetMapping("/active")
    public R<List<GisWarningPopupVo>> active() {
        return R.ok(popupService.listActive());
    }

    /**
     * 分页查询提示窗列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @SaCheckPermission("gis:warningPopup:list")
    @GetMapping("/list")
    public R<PageResult<GisWarningPopupVo>> list(GisWarningPopupBo bo, PageQuery pageQuery) {
        return R.ok(popupService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询提示窗详情。
     *
     * @param popupId 提示窗ID
     * @return 提示窗详情
     */
    @SaCheckPermission("gis:warningPopup:query")
    @GetMapping("/{popupId}")
    public R<GisWarningPopupVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long popupId) {
        return R.ok(popupService.queryById(popupId));
    }

    /**
     * 查询该提示窗本轮触发过的预警记录。
     *
     * @param popupId 提示窗ID
     * @return 预警记录列表
     */
    @SaCheckPermission("gis:warningPopup:query")
    @GetMapping("/{popupId}/warnings")
    public R<List<GisWarningPopupRecordVo>> warnings(
        @NotNull(message = "主键不能为空") @PathVariable Long popupId) {
        return R.ok(popupService.listWarnings(popupId));
    }

    /**
     * 业务人员确认提示窗。
     *
     * @param popupId 提示窗ID
     * @param bo 确认备注
     * @return 操作结果
     */
    @SaCheckPermission("gis:warningPopup:confirm")
    @Log(title = "报警提示窗", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/confirm/{popupId}")
    public R<Boolean> confirm(@NotNull(message = "主键不能为空") @PathVariable Long popupId,
                              @RequestBody(required = false) GisWarningPopupBo bo) {
        return R.ok(popupService.confirm(popupId, bo == null ? null : bo.getConfirmRemark()));
    }
}
