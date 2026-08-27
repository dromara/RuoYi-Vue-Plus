package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisControlCommandExecuteBo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteLogVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.service.IGisControlCommandService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS远程控制指令控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/control-command")
public class GisControlCommandController extends BaseController {

    private final IGisControlCommandService controlCommandService;

    /** 查询远程控制指令列表。 */
    @SaCheckPermission("gis:controlCommand:list")
    @GetMapping("/list")
    public R<PageResult<GisControlCommandVo>> list(GisControlCommandBo bo, PageQuery pageQuery) {
        return R.ok(controlCommandService.queryPageList(bo, pageQuery));
    }

    /** 查询远程控制指令详情。 */
    @SaCheckPermission("gis:controlCommand:query")
    @GetMapping("/{commandId}")
    public R<GisControlCommandVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long commandId) {
        return R.ok(controlCommandService.queryById(commandId));
    }

    /** 查询远程控制指令执行日志。 */
    @SaCheckPermission("gis:controlCommand:query")
    @GetMapping("/{commandId}/execute-logs")
    public R<PageResult<GisControlCommandExecuteLogVo>> executeLogs(
        @NotNull(message = "主键不能为空") @PathVariable Long commandId, PageQuery pageQuery) {
        return R.ok(controlCommandService.queryExecuteLogs(commandId, pageQuery));
    }

    /** 新增远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:add")
    @Log(title = "远程控制指令", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisControlCommandBo bo) {
        return toAjax(controlCommandService.insertByBo(bo));
    }

    /** 修改远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:edit")
    @Log(title = "远程控制指令", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisControlCommandBo bo) {
        return toAjax(controlCommandService.updateByBo(bo));
    }

    /** 删除远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:remove")
    @Log(title = "远程控制指令", businessType = BusinessType.DELETE)
    @DeleteMapping("/{commandIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] commandIds) {
        return toAjax(controlCommandService.deleteWithValidByIds(List.of(commandIds), true));
    }

    /** 远程控制前置校验。 */
    @SaCheckPermission("gis:controlCommand:send")
    @PostMapping("/precheck")
    public R<Boolean> precheck(@RequestBody GisControlCommandBo bo) {
        return R.ok(controlCommandService.precheck(bo));
    }

    /** 二次认证预留入口。 */
    @SaCheckPermission("gis:controlCommand:auth")
    @Log(title = "远程控制指令认证", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/auth")
    public R<Void> auth(@RequestBody GisControlCommandBo bo) {
        return toAjax(controlCommandService.auth(bo));
    }

    /** 发送远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:send")
    @Log(title = "远程控制指令发送", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/send/{commandId}")
    public R<GisControlCommandVo> send(
        @NotNull(message = "指令ID不能为空") @PathVariable Long commandId) {
        return R.ok(controlCommandService.send(commandId));
    }

    /** 按设备SN同步执行远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:send")
    @Log(title = "远程控制指令执行", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/execute")
    public R<GisControlCommandExecuteResultVo> execute(
        @Validated @RequestBody GisControlCommandExecuteBo bo) {
        return R.ok(controlCommandService.execute(bo));
    }

    /** 撤销远程控制指令。 */
    @SaCheckPermission("gis:controlCommand:cancel")
    @Log(title = "远程控制指令撤销", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/{commandId}/cancel")
    public R<Boolean> cancel(@PathVariable Long commandId) {
        return R.ok(controlCommandService.cancel(commandId));
    }

    /** 撤销指定执行日志（Outbox）记录。 */
    @SaCheckPermission("gis:controlCommand:cancel")
    @Log(title = "远程控制指令执行日志撤销", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PostMapping("/outbox/{outboxId}/cancel")
    public R<Boolean> cancelOutbox(@PathVariable Long outboxId) {
        return R.ok(controlCommandService.cancelOutbox(outboxId));
    }
}
