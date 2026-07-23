package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.dromara.gis.service.IGisMapService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
     * 查询地图关联设施。
     *
     * @param bo 查询条件
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/relations")
    public R<GisMapRelationResultVo> relations(GisMapRelationBo bo) {
        return R.ok(mapService.queryRelations(bo));
    }

    /**
     * 查询地图周边设施。
     *
     * @param bo 查询条件
     */
    @SaCheckPermission("gis:map:query")
    @GetMapping("/nearby")
    public R<GisMapNearbyResultVo> nearby(GisMapNearbyBo bo) {
        return R.ok(mapService.queryNearby(bo));
    }

}
