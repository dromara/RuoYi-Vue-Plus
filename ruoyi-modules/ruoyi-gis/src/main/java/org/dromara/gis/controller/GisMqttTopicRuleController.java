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
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.service.IGisMqttTopicRuleService;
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
 * GIS MQTT Topic规则控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/mqtt-topic-rule")
public class GisMqttTopicRuleController extends BaseController {

    private final IGisMqttTopicRuleService topicRuleService;

    /** 查询MQTT Topic规则列表。 */
    @SaCheckPermission("gis:mqttTopicRule:list")
    @GetMapping("/list")
    public R<PageResult<GisMqttTopicRuleVo>> list(GisMqttTopicRuleBo bo, PageQuery pageQuery) {
        return R.ok(topicRuleService.queryPageList(bo, pageQuery));
    }

    /** 获取MQTT Topic规则详情。 */
    @SaCheckPermission("gis:mqttTopicRule:query")
    @GetMapping("/{ruleId}")
    public R<GisMqttTopicRuleVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long ruleId) {
        return R.ok(topicRuleService.queryById(ruleId));
    }

    /** 新增MQTT Topic规则。 */
    @SaCheckPermission("gis:mqttTopicRule:add")
    @Log(title = "MQTT Topic路由规则", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMqttTopicRuleBo bo) {
        return toAjax(topicRuleService.insertByBo(bo));
    }

    /** 修改MQTT Topic规则。 */
    @SaCheckPermission("gis:mqttTopicRule:edit")
    @Log(title = "MQTT Topic路由规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMqttTopicRuleBo bo) {
        return toAjax(topicRuleService.updateByBo(bo));
    }

    /** 修改MQTT Topic规则状态。 */
    @SaCheckPermission("gis:mqttTopicRule:edit")
    @Log(title = "MQTT Topic路由规则", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> changeStatus(@RequestBody GisMqttTopicRuleBo bo) {
        return toAjax(topicRuleService.updateStatus(bo.getRuleId(), bo.getStatus()));
    }

    /** 删除MQTT Topic规则。 */
    @SaCheckPermission("gis:mqttTopicRule:remove")
    @Log(title = "MQTT Topic路由规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ruleIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ruleIds) {
        return toAjax(topicRuleService.deleteWithValidByIds(List.of(ruleIds), true));
    }
}
