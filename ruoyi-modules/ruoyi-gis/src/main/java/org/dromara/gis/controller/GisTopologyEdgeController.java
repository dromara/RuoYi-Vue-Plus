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
import org.dromara.system.service.ISysFormLockService;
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
 * GIS轻量拓扑边关系控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/topology-edge")
public class GisTopologyEdgeController extends BaseController {

    private final IGisTopologyEdgeService topologyEdgeService;
    private final ISysFormLockService formLockService;

    /**
     * 查询GIS轻量拓扑边关系列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS轻量拓扑边关系分页列表
     */
    @SaCheckPermission("gis:topology-edge:list")
    @GetMapping("/list")
    public R<PageResult<GisTopologyEdgeVo>> list(GisTopologyEdgeBo bo, PageQuery pageQuery) {
        return R.ok(topologyEdgeService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出GIS轻量拓扑边关系列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:topology-edge:export")
    @Log(title = "GIS轻量拓扑关系", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisTopologyEdgeBo bo, HttpServletResponse response) {
        List<GisTopologyEdgeVo> list = topologyEdgeService.queryList(bo);
        ExcelBuilder.of(list, GisTopologyEdgeVo.class).sheetName("GIS轻量拓扑关系").toResponse(response);
    }

    /**
     * 获取GIS轻量拓扑边关系详情。
     *
     * @param edgeId 拓扑边ID
     * @return GIS轻量拓扑边关系详情
     */
    @SaCheckPermission("gis:topology-edge:query")
    @GetMapping("/{edgeId}")
    public R<GisTopologyEdgeVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long edgeId) {
        return R.ok(topologyEdgeService.queryById(edgeId));
    }

    /**
     * 新增GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 操作结果
     */
    @SaCheckPermission("gis:topology-edge:add")
    @Log(title = "GIS轻量拓扑关系", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.insertByBo(bo));
    }

    /**
     * 修改GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 操作结果
     */
    @SaCheckPermission("gis:topology-edge:edit")
    @Log(title = "GIS轻量拓扑关系", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        formLockService.checkOwned("gis:topology-edge", String.valueOf(bo.getEdgeId()));
        return toAjax(topologyEdgeService.updateByBo(bo));
    }

    /**
     * 修改GIS轻量拓扑边关系状态。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 操作结果
     */
    @SaCheckPermission("gis:topology-edge:status")
    @Log(title = "GIS轻量拓扑关系", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.updateStatus(bo.getEdgeId(), bo.getStatus()));
    }

    /**
     * 删除GIS轻量拓扑边关系。
     *
     * @param edgeIds 拓扑边ID数组
     * @return 操作结果
     */
    @SaCheckPermission("gis:topology-edge:remove")
    @Log(title = "GIS轻量拓扑关系", businessType = BusinessType.DELETE)
    @DeleteMapping("/{edgeIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] edgeIds) {
        return toAjax(topologyEdgeService.deleteWithValidByIds(List.of(edgeIds), true));
    }
}
