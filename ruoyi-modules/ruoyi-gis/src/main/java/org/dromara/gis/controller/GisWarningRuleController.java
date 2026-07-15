package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import org.dromara.gis.domain.bo.GisWarningRuleBo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.service.IGisWarningRuleService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * GIS预警规则控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/warning-rule")
public class GisWarningRuleController extends BaseController {

    private final IGisWarningRuleService warningRuleService;

    /** 查询预警规则列表。 */
    @SaCheckPermission("gis:warning-rule:list")
    @GetMapping("/list")
    public R<PageResult<GisWarningRuleVo>> list(GisWarningRuleBo bo, PageQuery pageQuery) {
        return R.ok(warningRuleService.queryPageList(bo, pageQuery));
    }

    /** 查询预警规则详情。 */
    @SaCheckPermission("gis:warning-rule:query")
    @GetMapping("/{ruleId}")
    public R<GisWarningRuleVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long ruleId) {
        return R.ok(warningRuleService.queryById(ruleId));
    }

    /** 新增预警规则。 */
    @SaCheckPermission("gis:warning-rule:add")
    @Log(title = "预警规则", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisWarningRuleBo bo) {
        return toAjax(warningRuleService.insertByBo(bo));
    }

    /** 修改预警规则。 */
    @SaCheckPermission("gis:warning-rule:edit")
    @Log(title = "预警规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisWarningRuleBo bo) {
        return toAjax(warningRuleService.updateByBo(bo));
    }

    /** 修改预警规则状态。 */
    @SaCheckPermission("gis:warning-rule:status")
    @Log(title = "预警规则", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisWarningRuleBo bo) {
        return toAjax(warningRuleService.updateStatus(bo.getRuleId(), bo.getStatus()));
    }

    /** 删除预警规则。 */
    @SaCheckPermission("gis:warning-rule:remove")
    @Log(title = "预警规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ruleIds}")
    public R<Void> remove(@PathVariable Long[] ruleIds) {
        return toAjax(warningRuleService.deleteWithValidByIds(java.util.List.of(ruleIds), true));
    }
}
