package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisPopupConfigBo;
import org.dromara.gis.domain.vo.GisPopupConfigVo;
import org.dromara.gis.service.IGisPopupConfigService;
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
 * GIS弹窗配置
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/popup-config")
public class GisPopupConfigController extends BaseController {

    private final IGisPopupConfigService popupConfigService;

    /**
     * 查询弹窗配置列表。
     */
    @SaCheckPermission("gis:popupConfig:list")
    @GetMapping("/list")
    public R<PageResult<GisPopupConfigVo>> list(GisPopupConfigBo bo, PageQuery pageQuery) {
        return R.ok(popupConfigService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出弹窗配置列表。
     */
    @SaCheckPermission("gis:popupConfig:export")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPopupConfigBo bo, HttpServletResponse response) {
        List<GisPopupConfigVo> list = popupConfigService.queryList(bo);
        ExcelBuilder.of(list, GisPopupConfigVo.class).sheetName("GIS弹窗配置").toResponse(response);
    }

    /**
     * 获取弹窗配置详细信息。
     *
     * @param configId 配置ID
     */
    @SaCheckPermission("gis:popupConfig:query")
    @GetMapping("/{configId}")
    public R<GisPopupConfigVo> getInfo(@NotNull(message = "配置ID不能为空")
                                       @PathVariable Long configId) {
        return R.ok(popupConfigService.queryById(configId));
    }

    /**
     * 新增弹窗配置。
     */
    @SaCheckPermission("gis:popupConfig:add")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPopupConfigBo bo) {
        return toAjax(popupConfigService.insertByBo(bo));
    }

    /**
     * 修改弹窗配置。
     */
    @SaCheckPermission("gis:popupConfig:edit")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPopupConfigBo bo) {
        return toAjax(popupConfigService.updateByBo(bo));
    }

    /**
     * 删除弹窗配置。
     *
     * @param configIds 配置ID数组
     */
    @SaCheckPermission("gis:popupConfig:remove")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{configIds}")
    public R<Void> remove(@NotEmpty(message = "配置ID不能为空")
                          @PathVariable Long[] configIds) {
        return toAjax(popupConfigService.deleteWithValidByIds(List.of(configIds), true));
    }
}
