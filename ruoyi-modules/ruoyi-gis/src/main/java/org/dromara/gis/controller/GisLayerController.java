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
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.service.IGisLayerService;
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
 * GIS图层发布配置控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/layer")
public class GisLayerController extends BaseController {

    private final IGisLayerService layerService;

    /**
     * 查询GIS图层发布配置列表。
     */
    @SaCheckPermission("gis:layer:list")
    @GetMapping("/list")
    public R<PageResult<GisLayerVo>> list(GisLayerBo bo, PageQuery pageQuery) {
        return R.ok(layerService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询已发布的图层列表。
     */
    @GetMapping("/published")
    public R<List<GisLayerVo>> publishedLayers() {
        return R.ok(layerService.queryPublishedLayers());
    }

    /**
     * 查询GIS图层发布配置列表（不分页）。
     */
    @SaCheckPermission("gis:layer:list")
    @GetMapping("/listAll")
    public R<List<GisLayerVo>> listAll(GisLayerBo bo) {
        return R.ok(layerService.queryList(bo));
    }

    /**
     * 获取GIS图层发布配置详情。
     *
     * @param id 主键
     */
    @SaCheckPermission("gis:layer:query")
    @GetMapping("/{id}")
    public R<GisLayerVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long id) {
        return R.ok(layerService.queryById(id));
    }

    /**
     * 新增GIS图层发布配置。
     */
    @SaCheckPermission("gis:layer:add")
    @Log(title = "GIS图层发布配置", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisLayerBo bo) {
        return toAjax(layerService.insertByBo(bo));
    }

    /**
     * 修改GIS图层发布配置。
     */
    @SaCheckPermission("gis:layer:edit")
    @Log(title = "GIS图层发布配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisLayerBo bo) {
        return toAjax(layerService.updateByBo(bo));
    }

    /**
     * 修改图层可见状态。
     */
    @SaCheckPermission("gis:layer:edit")
    @Log(title = "GIS图层发布配置", businessType = BusinessType.UPDATE)
    @PutMapping("/visible")
    public R<Void> changeVisible(@NotNull(message = "图层ID不能为空") Long id,
                                  @NotNull(message = "可见状态不能为空") Boolean visible) {
        return toAjax(layerService.updateVisible(id, visible));
    }

    /**
     * 修改图层发布状态。
     */
    @SaCheckPermission("gis:layer:publish")
    @Log(title = "GIS图层发布配置", businessType = BusinessType.UPDATE)
    @PutMapping("/publish")
    public R<Void> changePublished(@NotNull(message = "图层ID不能为空") Long id,
                                    @NotNull(message = "发布状态不能为空") Boolean published) {
        return toAjax(layerService.updatePublished(id, published));
    }

    /**
     * 删除GIS图层发布配置。
     *
     * @param ids 主键数组
     */
    @SaCheckPermission("gis:layer:remove")
    @Log(title = "GIS图层发布配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return toAjax(layerService.deleteWithValidByIds(List.of(ids), true));
    }
}
