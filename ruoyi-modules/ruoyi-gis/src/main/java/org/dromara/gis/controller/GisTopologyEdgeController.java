package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.service.IGisTopologyEdgeService;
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
 * GIS上下游拓扑边
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/topology-edge")
public class GisTopologyEdgeController extends BaseController {

    private final IGisTopologyEdgeService topologyEdgeService;

    /**
     * 查询上下游拓扑边列表。
     */
    @SaCheckPermission("gis:topologyEdge:list")
    @GetMapping("/list")
    public R<PageResult<GisTopologyEdgeVo>> list(GisTopologyEdgeBo bo, PageQuery pageQuery) {
        return R.ok(topologyEdgeService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出上下游拓扑边列表。
     */
    @SaCheckPermission("gis:topologyEdge:export")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisTopologyEdgeBo bo, HttpServletResponse response) {
        List<GisTopologyEdgeVo> list = topologyEdgeService.queryList(bo);
        ExcelBuilder.of(list, GisTopologyEdgeVo.class).sheetName("GIS上下游拓扑").toResponse(response);
    }

    /**
     * 获取上下游拓扑边详细信息。
     *
     * @param edgeId 拓扑边ID
     */
    @SaCheckPermission("gis:topologyEdge:query")
    @GetMapping("/{edgeId}")
    public R<GisTopologyEdgeVo> getInfo(@NotNull(message = "拓扑边ID不能为空")
                                        @PathVariable Long edgeId) {
        return R.ok(topologyEdgeService.queryById(edgeId));
    }

    /**
     * 新增上下游拓扑边。
     */
    @SaCheckPermission("gis:topologyEdge:add")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.insertByBo(bo));
    }

    /**
     * 修改上下游拓扑边。
     */
    @SaCheckPermission("gis:topologyEdge:edit")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.updateByBo(bo));
    }

    /**
     * 删除上下游拓扑边。
     *
     * @param edgeIds 拓扑边ID数组
     */
    @SaCheckPermission("gis:topologyEdge:remove")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.DELETE)
    @DeleteMapping("/{edgeIds}")
    public R<Void> remove(@NotEmpty(message = "拓扑边ID不能为空")
                          @PathVariable Long[] edgeIds) {
        return toAjax(topologyEdgeService.deleteWithValidByIds(List.of(edgeIds), true));
    }
}
