package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS地图要素
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/map")
public class GisMapController extends BaseController {

    private final IGisSpatialFeatureService spatialFeatureService;

    /**
     * 查询地图空间要素列表。
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/features")
    public R<List<GisSpatialFeatureVo>> features(GisSpatialFeatureBo bo) {
        return R.ok(spatialFeatureService.queryMapFeatures(bo));
    }
}
