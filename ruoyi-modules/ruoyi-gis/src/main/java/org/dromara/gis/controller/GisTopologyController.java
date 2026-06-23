package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.service.IGisTopologyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GIS轻量拓扑查询控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/topology")
public class GisTopologyController extends BaseController {

    private final IGisTopologyService topologyService;

    /**
     * 查询指定业务对象拓扑关系。
     *
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 拓扑查询结果
     */
    @SaCheckPermission("gis:topology:query")
    @GetMapping("/{bizType}/{bizId}")
    public R<GisTopologyResultVo> topology(@NotBlank(message = "业务对象类型不能为空") @PathVariable String bizType,
                                           @NotNull(message = "业务对象ID不能为空") @PathVariable Long bizId) {
        return R.ok(topologyService.queryTopology(bizType, bizId));
    }
}
