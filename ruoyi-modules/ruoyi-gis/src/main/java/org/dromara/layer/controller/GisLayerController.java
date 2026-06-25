package org.dromara.layer.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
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

import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.domain.bo.GisLayerBo;
import org.dromara.layer.domain.bo.GisLayerQueryBo;
import org.dromara.layer.domain.vo.GisLayerConfigVo;
import org.dromara.layer.domain.vo.GisLayerVo;
import org.dromara.layer.service.IGeoServerPublishService;
import org.dromara.layer.service.IGisLayerService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

/**
 * GIS 图层发布配置。
 *
 * @author gssong
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/layer")
public class GisLayerController extends BaseController {

    private final IGisLayerService gisLayerService;
    private final IGeoServerPublishService geoServerPublishService;

    /**
     * 查询GIS图层列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 图层分页列表
     */
    @SaCheckPermission("resource:gisLayer:list")
    @GetMapping("/list")
    public PageResult<GisLayerVo> list(GisLayerQueryBo bo, PageQuery pageQuery) {
        return gisLayerService.queryPageList(bo, pageQuery);
    }

    /**
     * 查询前端地图可加载图层配置。
     *
     * @return 地图图层配置列表
     */
    @GetMapping("/mapList")
    public R<List<GisLayerConfigVo>> mapList() {
        return R.ok(gisLayerService.listMapLayers());
    }

    /**
     * 获取GIS图层详情。
     *
     * @param id 主键
     * @return 图层详情
     */
    @SaCheckPermission("resource:gisLayer:query")
    @GetMapping("/{id}")
    public R<GisLayerVo> getInfo(@PathVariable Long id) {
        return R.ok(gisLayerService.queryById(id));
    }

    /**
     * 新增GIS图层。
     *
     * @param bo 图层配置参数
     * @param file GeoJSON 文件
     * @return 操作结果
     */
    @SaCheckPermission("resource:gisLayer:add")
    @Log(title = "GIS图层", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> add(@Validated(AddGroup.class) GisLayerBo bo, @RequestPart("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return R.fail("GeoJSON文件不能为空");
        }
        return toAjax(gisLayerService.insertByBo(bo, file));
    }

    /**
     * 修改GIS图层。
     *
     * @param bo 图层配置参数
     * @return 操作结果
     */
    @SaCheckPermission("resource:gisLayer:update")
    @Log(title = "GIS图层", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisLayerBo bo) {
        return toAjax(gisLayerService.updateByBo(bo));
    }

    /**
     * 删除GIS图层。
     *
     * @param ids 主键数组
     * @return 操作结果
     */
    @SaCheckPermission("resource:gisLayer:delete")
    @Log(title = "GIS图层", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        return toAjax(gisLayerService.deleteWithValidByIds(Arrays.asList(ids)));
    }

    /**
     * 发布GeoServer图层。
     *
     * @param layerCode 图层编码
     * @return 操作结果
     */
    @SaCheckPermission("resource:gisLayer:publish")
    @Log(title = "GIS图层发布", businessType = BusinessType.UPDATE)
    @PostMapping("/{layerCode}/publish")
    public R<Void> publish(@PathVariable String layerCode) {
        GisLayer layer = gisLayerService.queryByLayerCode(layerCode);
        geoServerPublishService.publish(layer);
        return R.ok();
    }

}
