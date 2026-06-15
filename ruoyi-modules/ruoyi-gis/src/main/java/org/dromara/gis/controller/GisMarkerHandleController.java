package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMarkerHandleBo;
import org.dromara.gis.domain.vo.GisMarkerHandleVo;
import org.dromara.gis.service.IGisMarkerHandleService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS标注处理记录
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker-handle")
public class GisMarkerHandleController extends BaseController {

    private final IGisMarkerHandleService handleService;

    /**
     * 查询标注处理记录列表。
     */
    @SaCheckPermission("gis:markerHandle:list")
    @GetMapping("/list")
    public R<List<GisMarkerHandleVo>> list(GisMarkerHandleBo bo) {
        return R.ok(handleService.queryList(bo));
    }

    /**
     * 获取标注处理记录详细信息。
     *
     * @param handleId 处理记录ID
     */
    @SaCheckPermission("gis:markerHandle:query")
    @GetMapping("/{handleId}")
    public R<GisMarkerHandleVo> getInfo(@NotNull(message = "处理记录ID不能为空")
                                        @PathVariable Long handleId) {
        return R.ok(handleService.queryById(handleId));
    }

    /**
     * 新增标注处理记录。
     */
    @SaCheckPermission("gis:markerHandle:add")
    @Log(title = "GIS标注处理记录", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMarkerHandleBo bo) {
        return toAjax(handleService.insertByBo(bo));
    }

    /**
     * 删除标注处理记录。
     *
     * @param handleIds 处理记录ID数组
     */
    @SaCheckPermission("gis:markerHandle:remove")
    @Log(title = "GIS标注处理记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{handleIds}")
    public R<Void> remove(@NotEmpty(message = "处理记录ID不能为空")
                          @PathVariable Long[] handleIds) {
        return toAjax(handleService.deleteWithValidByIds(List.of(handleIds), true));
    }
}
