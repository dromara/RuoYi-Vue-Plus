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
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.service.IGisMarkerService;
import org.dromara.system.service.ISysFormLockService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GIS用户标注点控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker")
public class GisMarkerController extends BaseController {

    private final IGisMarkerService markerService;
    private final ISysFormLockService formLockService;

    /**
     * 查询GIS用户标注点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS用户标注点分页列表
     */
    @SaCheckPermission("gis:marker:list")
    @GetMapping("/list")
    public R<PageResult<GisMarkerVo>> list(GisMarkerBo bo, PageQuery pageQuery) {
        return R.ok(markerService.queryPageList(bo, pageQuery));
    }

    /**
     * 获取GIS用户标注点详情。
     *
     * @param markerId 标注点ID
     * @return GIS用户标注点详情
     */
    @SaCheckPermission("gis:marker:query")
    @GetMapping("/{markerId}")
    public R<GisMarkerVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long markerId) {
        return R.ok(markerService.queryById(markerId));
    }

    /**
     * 新增GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:add")
    @Log(title = "GIS用户标注点", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisMarkerBo bo) {
        return toAjax(markerService.insertByBo(bo));
    }

    /**
     * 修改GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:edit")
    @Log(title = "GIS用户标注点", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisMarkerBo bo) {
        formLockService.checkOwned("gis:marker", String.valueOf(bo.getMarkerId()));
        return toAjax(markerService.updateByBo(bo));
    }

    /**
     * 修改GIS用户标注点处理状态。
     *
     * @param bo GIS用户标注点
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:status")
    @Log(title = "GIS用户标注点", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisMarkerBo bo) {
        return toAjax(markerService.updateStatus(bo.getMarkerId(), bo.getProcessStatus()));
    }

    /**
     * 删除GIS用户标注点。
     *
     * @param markerIds 标注点ID数组
     * @return 操作结果
     */
    @SaCheckPermission("gis:marker:remove")
    @Log(title = "GIS用户标注点", businessType = BusinessType.DELETE)
    @DeleteMapping("/{markerIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] markerIds) {
        return toAjax(markerService.deleteWithValidByIds(List.of(markerIds), true));
    }
}
