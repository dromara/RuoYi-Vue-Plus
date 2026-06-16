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
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 排水节点控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipelineNode")
public class GisPipelineNodeController extends BaseController {

    private final IGisPipelineNodeService pipelineNodeService;

    /**
     * 查询排水节点列表。
     */
    @SaCheckPermission("gis:pipelineNode:list")
    @GetMapping("/list")
    public R<PageResult<GisPipelineNodeVo>> list(GisPipelineNodeBo bo, PageQuery pageQuery) {
        return R.ok(pipelineNodeService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取排水节点详情。
     *
     * @param nodeId 排水节点ID
     */
    @SaCheckPermission("gis:pipelineNode:query")
    @GetMapping("/{nodeId}")
    public R<GisPipelineNodeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long nodeId) {
        return R.ok(pipelineNodeService.queryById(nodeId));
    }

    /**
     * 新增排水节点。
     */
    @SaCheckPermission("gis:pipelineNode:add")
    @Log(title = "排水节点", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.insertByBo(bo));
    }

    /**
     * 修改排水节点。
     */
    @SaCheckPermission("gis:pipelineNode:edit")
    @Log(title = "排水节点", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.updateByBo(bo));
    }

    /**
     * 修改排水节点状态。
     */
    @SaCheckPermission("gis:pipelineNode:status")
    @Log(title = "排水节点", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisPipelineNodeBo bo) {
        return toAjax(pipelineNodeService.updateStatus(bo.getNodeId(), bo.getStatus()));
    }

    /**
     * 删除排水节点。
     *
     * @param nodeIds 排水节点ID数组
     */
    @SaCheckPermission("gis:pipelineNode:remove")
    @Log(title = "排水节点", businessType = BusinessType.DELETE)
    @DeleteMapping("/{nodeIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] nodeIds) {
        return toAjax(pipelineNodeService.deleteWithValidByIds(List.of(nodeIds), true));
    }
}
