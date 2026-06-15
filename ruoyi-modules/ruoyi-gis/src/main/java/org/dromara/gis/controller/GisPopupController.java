package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.vo.GisEmergencyFacilityVo;
import org.dromara.gis.domain.vo.GisPopupDetailVo;
import org.dromara.gis.domain.vo.GisPopupConfigVo;
import org.dromara.gis.domain.vo.GisTopologyDetailVo;
import org.dromara.gis.service.IGisMapDisplayService;
import org.dromara.gis.service.IGisPopupConfigService;
import org.dromara.gis.service.IGisTopologyEdgeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS弹窗详情
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/popup")
public class GisPopupController extends BaseController {

    private final IGisMapDisplayService mapDisplayService;
    private final IGisPopupConfigService popupConfigService;
    private final IGisTopologyEdgeService topologyEdgeService;

    /**
     * 查询弹窗聚合详情。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/{featureType}/{businessId}")
    public R<GisPopupDetailVo> detail(@PathVariable String featureType, @PathVariable Long businessId) {
        return R.ok(mapDisplayService.queryPopupDetail(featureType, businessId));
    }

    /**
     * 查询关联应急设施。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/{featureType}/{businessId}/emergency-facilities")
    public R<List<GisEmergencyFacilityVo>> emergencyFacilities(@PathVariable String featureType, @PathVariable Long businessId) {
        return R.ok(mapDisplayService.queryEmergencyFacilities(featureType, businessId));
    }

    /**
     * 查询弹窗业务数据配置树。
     *
     * @param featureType 要素类型
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/config-tree")
    public R<List<GisPopupConfigVo>> configTree(@RequestParam(required = false) String featureType) {
        return R.ok(popupConfigService.queryConfigTree(featureType));
    }

    /**
     * 查询弹窗上下游拓扑。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     */
    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/{featureType}/{businessId}/topology")
    public R<GisTopologyDetailVo> topology(@PathVariable String featureType, @PathVariable Long businessId) {
        return R.ok(topologyEdgeService.queryPopupTopology(featureType, businessId));
    }
}
