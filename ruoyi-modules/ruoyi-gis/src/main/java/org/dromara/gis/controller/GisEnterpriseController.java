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
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisEnterpriseService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 企业基础信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/enterprise")
public class GisEnterpriseController extends BaseController {

    private final IGisEnterpriseService enterpriseService;
    private final GisExcelImportService excelImportService;

    /**
     * 查询企业基础信息列表。
     */
    @SaCheckPermission("gis:enterprise:list")
    @GetMapping("/list")
    public R<PageResult<GisEnterpriseVo>> list(GisEnterpriseBo bo, PageQuery pageQuery) {
        return R.ok(enterpriseService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出企业基础信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:enterprise:export")
    @Log(title = "企业基础信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisEnterpriseBo bo, HttpServletResponse response) {
        List<GisEnterpriseVo> list = enterpriseService.queryList(bo);
        ExcelBuilder.of(list, GisEnterpriseVo.class).sheetName("企业基础信息").toResponse(response);
    }

    /**
     * 下载企业基础信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:enterprise:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisEnterpriseBo.class).sheetName("企业基础信息").toResponse(response);
    }

    /**
     * 导入企业基础信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:enterprise:import")
    @Log(title = "企业基础信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisEnterpriseBo> result = ExcelBuilder.read(file.getInputStream(), GisEnterpriseBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData(result, enterpriseService::insertByBo, GisEnterpriseBo::getEnterpriseCode));
    }

    /**
     * 获取企业基础信息详情。
     *
     * @param enterpriseId 企业ID
     */
    @SaCheckPermission("gis:enterprise:query")
    @GetMapping("/{enterpriseId}")
    public R<GisEnterpriseVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long enterpriseId) {
        return R.ok(enterpriseService.queryById(enterpriseId));
    }

    /**
     * 新增企业基础信息。
     */
    @SaCheckPermission("gis:enterprise:add")
    @Log(title = "企业基础信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisEnterpriseBo bo) {
        return toAjax(enterpriseService.insertByBo(bo));
    }

    /**
     * 修改企业基础信息。
     */
    @SaCheckPermission("gis:enterprise:edit")
    @Log(title = "企业基础信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEnterpriseBo bo) {
        return toAjax(enterpriseService.updateByBo(bo));
    }

    /**
     * 修改企业状态。
     */
    @SaCheckPermission("gis:enterprise:status")
    @Log(title = "企业基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisEnterpriseBo bo) {
        return toAjax(enterpriseService.updateStatus(bo.getEnterpriseId(), bo.getStatus()));
    }

    /**
     * 删除企业基础信息。
     *
     * @param enterpriseIds 企业ID数组
     */
    @SaCheckPermission("gis:enterprise:remove")
    @Log(title = "企业基础信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{enterpriseIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] enterpriseIds) {
        return toAjax(enterpriseService.deleteWithValidByIds(List.of(enterpriseIds), true));
    }
}
