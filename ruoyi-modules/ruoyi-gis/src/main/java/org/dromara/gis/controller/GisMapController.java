package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapConfigVo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.dromara.gis.service.IGisMapService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS地图控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/map")
public class GisMapController extends BaseController {

    private final IGisMapService mapService;

    /**
     * 获取地图基础配置。
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/config")
    public R<GisMapConfigVo> config() {
        return R.ok(mapService.getConfig());
    }

    /**
     * 查询地图图层列表。
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/layers")
    public R<List<GisMapLayerVo>> layers() {
        return R.ok(mapService.queryLayers());
    }

    /**
     * 查询地图图层数据。
     *
     * @param bo 查询条件
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/layer-data")
    public R<List<GisMapLayerDataVo>> layerData(GisMapLayerDataBo bo) {
        return R.ok(mapService.queryLayerData(bo));
    }

    /**
     * 检索地图要素。
     *
     * @param bo 检索条件
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/search")
    public R<GisMapSearchResultVo> search(GisMapSearchBo bo) {
        return R.ok(mapService.search(bo));
    }

    /**
     * 查询地图要素详情。
     *
     * @param bo 查询条件
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/feature-detail")
    public R<GisMapFeatureDetailVo> featureDetail(GisMapFeatureDetailBo bo) {
        return R.ok(mapService.queryFeatureDetail(bo));
    }

    /**
     * 保存用户图层偏好。
     */
    @SaCheckPermission("gis:map:preference")
    @PostMapping("/layer-preference")
    public R<Void> layerPreference(@RequestBody GisMapLayerPreferenceBo bo) {
        return toAjax(mapService.saveLayerPreference(bo));
    }
}
