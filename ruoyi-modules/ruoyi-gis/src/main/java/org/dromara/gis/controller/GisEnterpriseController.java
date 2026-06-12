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
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.service.IGisEnterpriseService;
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
 * GIS企业信息
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/enterprise")
public class GisEnterpriseController extends BaseController {

    private final IGisEnterpriseService enterpriseService;

    /**
     * 查询企业信息列表。
     */
    @SaCheckPermission("gis:enterprise:list")
    @GetMapping("/list")
    public R<PageResult<GisEnterpriseVo>> list(GisEnterpriseBo bo, PageQuery pageQuery) {
        return R.ok(enterpriseService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出企业信息列表。
     */
    @SaCheckPermission("gis:enterprise:export")
    @Log(title = "GIS企业信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEnterpriseBo bo, HttpServletResponse response) {
        List<GisEnterpriseVo> list = enterpriseService.queryList(bo);
        ExcelBuilder.of(list, GisEnterpriseVo.class).sheetName("GIS企业信息").toResponse(response);
    }

    /**
     * 获取企业信息详细信息。
     *
     * @param enterpriseId 企业ID
     */
    @SaCheckPermission("gis:enterprise:query")
    @GetMapping("/{enterpriseId}")
    public R<GisEnterpriseVo> getInfo(@NotNull(message = "企业ID不能为空")
                                      @PathVariable Long enterpriseId) {
        return R.ok(enterpriseService.queryById(enterpriseId));
    }

    /**
     * 新增企业信息。
     */
    @SaCheckPermission("gis:enterprise:add")
    @Log(title = "GIS企业信息", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEnterpriseBo bo) {
        return toAjax(enterpriseService.insertByBo(bo));
    }

    /**
     * 修改企业信息。
     */
    @SaCheckPermission("gis:enterprise:edit")
    @Log(title = "GIS企业信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEnterpriseBo bo) {
        return toAjax(enterpriseService.updateByBo(bo));
    }

    /**
     * 删除企业信息。
     *
     * @param enterpriseIds 企业ID数组
     */
    @SaCheckPermission("gis:enterprise:remove")
    @Log(title = "GIS企业信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{enterpriseIds}")
    public R<Void> remove(@NotEmpty(message = "企业ID不能为空")
                          @PathVariable Long[] enterpriseIds) {
        return toAjax(enterpriseService.deleteWithValidByIds(List.of(enterpriseIds), true));
    }
}
