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
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.service.IGisRiverService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 河道基础信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/river")
public class GisRiverController extends BaseController {

    private final IGisRiverService riverService;

    /**
     * 查询河道基础信息列表。
     */
    @SaCheckPermission("gis:river:list")
    @GetMapping("/list")
    public R<PageResult<GisRiverVo>> list(GisRiverBo bo, PageQuery pageQuery) {
        return R.ok(riverService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取河道基础信息详情。
     *
     * @param riverId 河道ID
     */
    @SaCheckPermission("gis:river:query")
    @GetMapping("/{riverId}")
    public R<GisRiverVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long riverId) {
        return R.ok(riverService.queryById(riverId));
    }

    /**
     * 新增河道基础信息。
     */
    @SaCheckPermission("gis:river:add")
    @Log(title = "河道基础信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisRiverBo bo) {
        return toAjax(riverService.insertByBo(bo));
    }

    /**
     * 修改河道基础信息。
     */
    @SaCheckPermission("gis:river:edit")
    @Log(title = "河道基础信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisRiverBo bo) {
        return toAjax(riverService.updateByBo(bo));
    }

    /**
     * 修改河道状态。
     */
    @SaCheckPermission("gis:river:status")
    @Log(title = "河道基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisRiverBo bo) {
        return toAjax(riverService.updateStatus(bo.getRiverId(), bo.getStatus()));
    }

    /**
     * 删除河道基础信息。
     *
     * @param riverIds 河道ID数组
     */
    @SaCheckPermission("gis:river:remove")
    @Log(title = "河道基础信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{riverIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] riverIds) {
        return toAjax(riverService.deleteWithValidByIds(List.of(riverIds), true));
    }
}
