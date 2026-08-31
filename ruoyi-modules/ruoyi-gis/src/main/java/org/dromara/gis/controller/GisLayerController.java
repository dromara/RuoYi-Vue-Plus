package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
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
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.PipelinePublishBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.domain.vo.ShpImportResultVo;
import org.dromara.gis.service.IGisLayerService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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
    @SaCheckPermission("gis:layer:list")
    @GetMapping("/published")
    public R<List<GisLayerVo>> publishedLayers() {
        return R.ok(layerService.queryPublishedLayers());
    }

    /**
     * 保存当前用户图层偏好。
     *
     * @param bo 图层偏好
     */
    @SaCheckPermission("gis:layer:preference")
    @PostMapping("/preference")
    public R<Void> saveLayerPreference(@RequestBody GisMapLayerPreferenceBo bo) {
        return toAjax(layerService.saveLayerPreference(bo));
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

    @SaCheckPermission("gis:layer:list")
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

    /**
     * 发布管线数据到 GeoServer。
     * <p>
     * 传入已解析的管线数据列表，生成 Shapefile 并发布到 GeoServer。
     * </p>
     */

    @Log(title = "管线数据发布", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/publishPipeline")
    public R<GisLayerVo> publishPipeline(@Validated(AddGroup.class) @RequestBody PipelinePublishBo bo) {
        return R.ok(layerService.publishPipelineData(bo));
    }

    /**
     * 从 Excel 文件导入并发布 GIS 数据。
     * <p>
     * 解析上传的 Excel 文件，生成 Shapefile 并发布到 GeoServer。
     * 支持管线数据（dataType=pipeline）和管点数据（dataType=point）。
     * </p>
     *
     * @param file       Excel 文件（.xlsx/.xls）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码（数据库唯一标识）
     * @param dataType   数据类型：pipeline（管线，默认）或 point（管点）
     * @param wellType  WellType 1-雨水篦（RAIN_GRATE） 2-雨水井（RAIN_WELL）
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param srs        坐标系（可选，默认 EPSG:4548）
     * @return 发布后的图层信息
     */
    @SaCheckPermission("gis:layer:publish")
    @Log(title = "GIS数据Excel导入发布", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/importAndPublish", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<GisLayerVo> importAndPublish(
        @NotNull(message = "文件不能为空") @RequestPart("file") MultipartFile file,
        @NotBlank(message = "图层名称不能为空") @RequestParam("layerName") String layerName,
        @NotBlank(message = "图层编码不能为空") @RequestParam("layerCode") String layerCode,
        @RequestParam(value = "dataType", required = false, defaultValue = "pipeline") String dataType,
        @RequestParam(value = "wellType", required = false)String wellType,
        @RequestParam(value = "workspace", required = false) String workspace,
        @RequestParam(value = "srs", required = false) String srs) throws IOException {
        return R.ok(layerService.importAndPublishGisData(file, layerName, layerCode, dataType, wellType,workspace, srs));
    }

    /**
     * SHP ZIP 导入并发布
     *
     * @param file       SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param regionName 区域名称（可选，回填业务表区域字段）
     * @return 导入统计结果
     */
    @SaCheckPermission("gis:layer:publish")
    @Log(title = "GIS数据SHP导入发布", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/importShp", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<ShpImportResultVo> importShp(
        @NotNull(message = "文件不能为空") @RequestPart("file") MultipartFile file,
        @NotBlank(message = "图层名称不能为空") @RequestParam("layerName") String layerName,
        @NotBlank(message = "图层编码不能为空") @RequestParam("layerCode") String layerCode,
        @RequestParam(value = "workspace", required = false) String workspace,
        @RequestParam(value = "regionName", required = false) String regionName) throws IOException {
        return R.ok(layerService.importShpAndPublish(file, layerName, layerCode, workspace, regionName));
    }



    /**
     * 图层详情
     * @param id 管线ID 就是起点加下划线加上终点，如果是管点，ID就是点位
     */
    @GetMapping("/layerInfo")
    public R layerInfo(@RequestParam("id")String id, @RequestParam("type") String type){
        return R.ok(layerService.layerInfo(id,type));
    }
    /**
     *  数据列表
     */
    @GetMapping("/dataList")
    public R dataList(@RequestParam("bizType")String bizType){
        return R.ok(layerService.dataList(bizType));
    }

    /**
     * 数据详情
     */
    @GetMapping("/dataInfo")
    public R dataInfo(@RequestParam("id") Long id,@RequestParam("bizType") String bizType){
        return R.ok(layerService.dataInfo(id,bizType));
    }

    /**
     * 修改管点经纬度
     * <p>
     * 从 GeoServer WFS 获取图层数据，解析 coordinates 并转换为经纬度。
     * </p>
     *
     * @param typeName 图层名称（如hxq_ws_xian）
     * @return 坐标列表
     */
    @GetMapping("/parseCoordinatesUpdateLonLat")
    public R<Void> parseCoordinatesUpdateLonLat(@RequestParam("typeName") String typeName,@RequestParam("workspaceName")String workspaceName,@RequestParam("regionName")String regionName) {
        layerService.parseCoordinatesUpdateLonLat(typeName,workspaceName,regionName);
        return R.ok();
    }

}
