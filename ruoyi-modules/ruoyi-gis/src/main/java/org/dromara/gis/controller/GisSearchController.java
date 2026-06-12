package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;
import org.dromara.gis.service.IGisSpatialFeatureService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS全局检索
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/search")
public class GisSearchController extends BaseController {

    private final IGisSpatialFeatureService spatialFeatureService;

    /**
     * 全局检索空间要素。
     *
     * @param keyword 关键词
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/global")
    public R<List<GisSpatialFeatureVo>> global(@RequestParam String keyword) {
        return R.ok(spatialFeatureService.globalSearch(keyword));
    }
}
