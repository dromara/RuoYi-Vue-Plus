package org.dromara.system.controller.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.system.domain.bo.SysBusinessCodeGenerateBo;
import org.dromara.system.domain.bo.SysBusinessCodePreviewBo;
import org.dromara.system.domain.bo.SysBusinessCodeRuleBo;
import org.dromara.system.domain.vo.SysBusinessCodeRuleVo;
import org.dromara.system.service.ISysBusinessCodeRuleService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 业务编码规则控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/business-code-rule")
public class SysBusinessCodeRuleController extends BaseController {

    private final ISysBusinessCodeRuleService businessCodeRuleService;

    /**
     * 分页查询业务编码规则。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 规则分页数据
     */
    @SaCheckPermission("system:businessCodeRule:list")
    @GetMapping("/list")
    public R<PageResult<SysBusinessCodeRuleVo>> list(@Validated(QueryGroup.class) SysBusinessCodeRuleBo bo, PageQuery pageQuery) {
        return R.ok(businessCodeRuleService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出业务编码规则。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @Log(title = "业务编码规则", businessType = BusinessType.EXPORT)
    @SaCheckPermission("system:businessCodeRule:export")
    @PostMapping("/export")
    public void export(SysBusinessCodeRuleBo bo, HttpServletResponse response) {
        List<SysBusinessCodeRuleVo> list = businessCodeRuleService.queryList(bo);
        ExcelBuilder.of(list, SysBusinessCodeRuleVo.class).sheetName("业务编码规则").toResponse(response);
    }

    /**
     * 查询业务编码规则详情。
     *
     * @param ruleId 规则ID
     * @return 规则详情
     */
    @SaCheckPermission("system:businessCodeRule:query")
    @GetMapping("/{ruleId}")
    public R<SysBusinessCodeRuleVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long ruleId) {
        return R.ok(businessCodeRuleService.queryById(ruleId));
    }

    /**
     * 新增业务编码规则。
     *
     * @param bo 规则
     * @return 操作结果
     */
    @SaCheckPermission("system:businessCodeRule:add")
    @Log(title = "业务编码规则", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody SysBusinessCodeRuleBo bo) {
        return toAjax(businessCodeRuleService.insertByBo(bo));
    }

    /**
     * 修改业务编码规则。
     *
     * @param bo 规则
     * @return 操作结果
     */
    @SaCheckPermission("system:businessCodeRule:edit")
    @Log(title = "业务编码规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody SysBusinessCodeRuleBo bo) {
        return toAjax(businessCodeRuleService.updateByBo(bo));
    }

    /**
     * 修改业务编码规则状态。
     *
     * @param bo 规则状态
     * @return 操作结果
     */
    @SaCheckPermission("system:businessCodeRule:status")
    @Log(title = "业务编码规则状态修改", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/status")
    public R<Void> status(@RequestBody SysBusinessCodeRuleBo bo) {
        return toAjax(businessCodeRuleService.updateStatus(bo.getRuleId(), bo.getStatus()));
    }

    /**
     * 删除业务编码规则。
     *
     * @param ruleIds 规则ID数组
     * @return 操作结果
     */
    @SaCheckPermission("system:businessCodeRule:remove")
    @Log(title = "业务编码规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ruleIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ruleIds) {
        return toAjax(businessCodeRuleService.deleteWithValidByIds(List.of(ruleIds), true));
    }

    /**
     * 预览业务编码。
     *
     * @param bo 预览请求
     * @return 编码示例
     */
    @PostMapping("/preview")
    public R<String> preview(@RequestBody SysBusinessCodePreviewBo bo) {
        return R.ok("操作成功", businessCodeRuleService.previewCode(bo));
    }

    /**
     * 正式生成业务编码。
     *
     * @param bo 取号请求
     * @return 业务编码
     */
    @PostMapping("/generate")
    public R<String> generate(@RequestBody SysBusinessCodeGenerateBo bo) {
        return R.ok(businessCodeRuleService.generateCode(bo));
    }
}
