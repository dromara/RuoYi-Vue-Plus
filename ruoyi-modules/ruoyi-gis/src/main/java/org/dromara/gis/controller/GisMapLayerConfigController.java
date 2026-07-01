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
import org.dromara.gis.domain.bo.GisMapLayerConfigBo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;
import org.dromara.gis.service.IGisMapLayerConfigService;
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
 * GIS地图图层配置控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/mapLayer")
public class GisMapLayerConfigController extends BaseController {

    private final IGisMapLayerConfigService layerConfigService;
    private final ISysFormLockService formLockService;

    /**
     * 查询GIS地图图层配置列表。
     */
    @SaCheckPermission("gis:mapLayer:list")
    @GetMapping("/list")
    public R<PageResult<GisMapLayerConfigVo>> list(GisMapLayerConfigBo bo, PageQuery pageQuery) {
        return R.ok(layerConfigService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取GIS地图图层配置详情。
     *
     * @param layerId 图层ID
     */
    @SaCheckPermission("gis:mapLayer:query")
    @GetMapping("/{layerId}")
    public R<GisMapLayerConfigVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long layerId) {
        return R.ok(layerConfigService.queryById(layerId));
    }

    /**
     * 新增GIS地图图层配置。
     */
    @SaCheckPermission("gis:mapLayer:add")
    @Log(title = "GIS地图图层配置", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMapLayerConfigBo bo) {
        return toAjax(layerConfigService.insertByBo(bo));
    }

    /**
     * 修改GIS地图图层配置。
     */
    @SaCheckPermission("gis:mapLayer:edit")
    @Log(title = "GIS地图图层配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMapLayerConfigBo bo) {
        formLockService.checkOwned("gis:map-layer", String.valueOf(bo.getLayerId()));
        return toAjax(layerConfigService.updateByBo(bo));
    }

    /**
     * 修改GIS地图图层状态。
     */
    @SaCheckPermission("gis:mapLayer:status")
    @Log(title = "GIS地图图层配置", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisMapLayerConfigBo bo) {
        return toAjax(layerConfigService.updateStatus(bo.getLayerId(), bo.getStatus()));
    }

    /**
     * 删除GIS地图图层配置。
     *
     * @param layerIds 图层ID数组
     */
    @SaCheckPermission("gis:mapLayer:remove")
    @Log(title = "GIS地图图层配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{layerIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] layerIds) {
        return toAjax(layerConfigService.deleteWithValidByIds(List.of(layerIds), true));
    }
}
