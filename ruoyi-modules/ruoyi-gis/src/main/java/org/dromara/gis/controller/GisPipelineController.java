package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.dto.GeoJsonFeatureCollectionDto;
import org.dromara.gis.domain.dto.GeoJsonFeatureDto;
import org.dromara.gis.domain.dto.GeoJsonPropertiesDto;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisPipelineService;
import org.dromara.system.service.ISysFormLockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 管网基础信息控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipeline")
public class GisPipelineController extends BaseController {

    private final IGisPipelineService pipelineService;
    private final GisExcelImportService excelImportService;
    private final GisAuditLogService auditLogService;
    private final ISysFormLockService formLockService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 查询管网基础信息列表。
     */
    @SaCheckPermission("gis:pipeline:list")
    @GetMapping("/list")
    public R<PageResult<GisPipelineVo>> list(GisPipelineBo bo, PageQuery pageQuery) {
        return R.ok(pipelineService.queryPageList(bo, pageQuery));
    }

    /**
     * 导出管网基础信息列表。
     *
     * @param bo       查询条件
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipeline:export")
    @Log(title = "管网基础信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPipelineBo bo, HttpServletResponse response) {
        List<GisPipelineVo> list = pipelineService.queryList(bo);
        ExcelBuilder.of(list, GisPipelineVo.class).sheetName("管网基础信息").toResponse(response);
        auditLogService.recordExport("pipeline", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出管网基础信息");
    }

    /**
     * 下载管网基础信息导入模板。
     *
     * @param response HTTP响应
     */
    @SaCheckPermission("gis:pipeline:import")
    @GetMapping("/template")
    public void template(HttpServletResponse response) {
        ExcelBuilder.of(new ArrayList<>(), GisPipelineBo.class).sheetName("管网基础信息").toResponse(response);
    }

    /**
     * 导入管网基础信息。
     *
     * @param file 导入文件
     */
    @SaCheckPermission("gis:pipeline:import")
    @Log(title = "管网基础信息", businessType = BusinessType.IMPORT)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Void> importData(@RequestPart("file") MultipartFile file) throws Exception {
        ExcelResult<GisPipelineBo> result = ExcelBuilder.read(file.getInputStream(), GisPipelineBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        return R.ok(excelImportService.importData("pipeline", file.getOriginalFilename(), result, pipelineService::insertByBo, GisPipelineBo::getPipelineCode));
    }

    /**
     * 按管网ID或起终点节点编号查询管网基础信息。
     *
     * @param bo 查询条件
     */
    @SaCheckPermission("gis:pipeline:query")
    @GetMapping("/info")
    public R<GisPipelineVo> getInfo(GisPipelineBo bo) {
        return R.ok(pipelineService.getInfo(bo));
    }

    /**
     * 获取管网基础信息详情。
     *
     * @param pipelineId 管网ID
     */
    @SaCheckPermission("gis:pipeline:query")
    @GetMapping("/{pipelineId}")
    public R<GisPipelineVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long pipelineId) {
        return R.ok(pipelineService.queryById(pipelineId));
    }



    /**
     * 新增管网基础信息。
     */
    @SaCheckPermission("gis:pipeline:add")
    @Log(title = "管网基础信息", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPipelineBo bo) {
        Boolean result = pipelineService.insertByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange("pipeline", bo.getPipelineId(), GisChangeOperationTypeEnum.INSERT,
                null, pipelineService.queryById(bo.getPipelineId()), "新增管网基础信息");
        }
        return toAjax(result);
    }

    /**
     * 修改管网基础信息。
     */
    @SaCheckPermission("gis:pipeline:edit")
    @Log(title = "管网基础信息", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPipelineBo bo) {
        formLockService.checkOwned("gis:pipeline", String.valueOf(bo.getPipelineId()));
        GisPipelineVo before = pipelineService.queryById(bo.getPipelineId());
        Boolean result = pipelineService.updateByBo(bo);
        if (Boolean.TRUE.equals(result)) {
            auditLogService.recordChange("pipeline", bo.getPipelineId(), GisChangeOperationTypeEnum.UPDATE,
                before, pipelineService.queryById(bo.getPipelineId()), "修改管网基础信息");
        }
        return toAjax(result);
    }

    /**
     * 修改管网状态。
     */
    @SaCheckPermission("gis:pipeline:status")
    @Log(title = "管网基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisPipelineBo bo) {
        GisPipelineVo before = pipelineService.queryById(bo.getPipelineId());
        Boolean result = pipelineService.updateStatus(bo.getPipelineId(), bo.getStatus());
        if (Boolean.TRUE.equals(result)) {
            GisChangeOperationTypeEnum operationType = GisCommonStatusEnum.ENABLED.getCode().equals(bo.getStatus())
                ? GisChangeOperationTypeEnum.ENABLE : GisChangeOperationTypeEnum.DISABLE;
            auditLogService.recordChange("pipeline", bo.getPipelineId(), operationType,
                before, pipelineService.queryById(bo.getPipelineId()), "修改管网状态");
        }
        return toAjax(result);
    }

    /**
     * 删除管网基础信息。
     *
     * @param pipelineIds 管网ID数组
     */
    @SaCheckPermission("gis:pipeline:remove")
    @Log(title = "管网基础信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{pipelineIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] pipelineIds) {
        List<GisPipelineVo> beforeList = List.of(pipelineIds).stream().map(pipelineService::queryById).toList();
        Boolean result = pipelineService.deleteWithValidByIds(List.of(pipelineIds), true);
        if (Boolean.TRUE.equals(result)) {
            for (GisPipelineVo before : beforeList) {
                if (before != null) {
                    auditLogService.recordChange("pipeline", before.getPipelineId(), GisChangeOperationTypeEnum.DELETE,
                        before, null, "删除管网基础信息");
                }
            }
        }
        return toAjax(result);
    }

    /**
     * 导入GeoJSON管网数据。
     * 解析GeoJSON文件，将数据存入gis_pipeline表。
     *
     * @param file GeoJSON文件
     * @return 导入结果
     */
    @PostMapping(value = "/importGeoJson", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<String> importGeoJson(@RequestPart("file") MultipartFile file) {
        try {
            // 1. 解析GeoJSON文件
            GeoJsonFeatureCollectionDto geoJsonData = objectMapper.readValue(
                file.getInputStream(), GeoJsonFeatureCollectionDto.class);

            if (geoJsonData.getFeatures() == null || geoJsonData.getFeatures().isEmpty()) {
                return R.fail("GeoJSON文件中没有找到有效的要素数据");
            }

            // 2. 转换并保存到数据库
            int successCount = 0;
            int failCount = 0;
            List<String> errorMessages = new ArrayList<>();

            for (GeoJsonFeatureDto feature : geoJsonData.getFeatures()) {
                try {
                    // 转换为业务对象
                    GisPipelineBo bo = convertFeatureToBo(feature);
                    // 保存到数据库
                    Boolean result = pipelineService.insertByBo(bo);
                    if (Boolean.TRUE.equals(result)) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                    errorMessages.add("要素[" + feature.getId() + "]导入失败: " + e.getMessage());
                }
            }



            String message = String.format("导入完成！成功：%d条，失败：%d条", successCount, failCount);
            if (!errorMessages.isEmpty()) {
                message += "。错误信息：" + String.join("; ", errorMessages.subList(0, Math.min(5, errorMessages.size())));
                if (errorMessages.size() > 5) {
                    message += "...等" + errorMessages.size() + "条错误";
                }
            }

            return R.ok(message);
        } catch (Exception e) {
            return R.fail("GeoJSON文件解析失败: " + e.getMessage());
        }
    }

    /**
     * 将GeoJSON要素转换为管网业务对象。
     *
     * @param feature GeoJSON要素
     * @return 管网业务对象
     */
    private GisPipelineBo convertFeatureToBo(GeoJsonFeatureDto feature) {
        GisPipelineBo bo = new GisPipelineBo();
        GeoJsonPropertiesDto props = feature.getProperties();

        if (props != null) {
            // 设置管网编号（使用OBJECTID或序号）
            bo.setPipelineCode(props.getObjectid() != null ?
                String.valueOf(props.getObjectid()) : String.valueOf(props.get序号()));

            // 设置管网名称（使用起终点号组合）
            String startNode = props.get起点点() != null ? props.get起点点() : "";
            String endNode = props.get终点点() != null ? props.get终点点() : "";
            bo.setPipelineCode(startNode + "-" + endNode);
            bo.setPipelineName(props.get所含管());
            bo.setStartNodeId(startNode);
            bo.setEndNodeId(endNode);
            // 设置管网类型（根据所含管判断）
            bo.setPipelineType("SEWAGE");

            // 设置长度
            bo.setTotalLength(props.get长度() != null ? props.get长度() : props.getShape_Leng());

            // 设置管径
            bo.setPipeDiameter(parsePipeDiameter(props.get管径()));

            // 设置管材
            bo.setPipeMaterial(props.get材质());

            bo.setRegionName(props.get所在道());



            // 设置埋深（取起点和终点的平均值）
            if (props.get起点埋() != null && props.get终点埋() != null) {
                bo.setBuriedDepth((props.get起点埋() + props.get终点埋()) / 2);
            } else if (props.get起点埋() != null) {
                bo.setBuriedDepth(props.get起点埋());
            }

            // 设置流向
            bo.setFlowDirection(props.get流向());

            // 设置几何JSON
            if (feature.getGeometry() != null) {
                try {
                    bo.setLineJson(objectMapper.writeValueAsString(feature.getGeometry()));
                } catch (Exception e) {
                    // 忽略序列化错误
                }
            }

            // 设置建设时间（如果有建设年）
            // bo.setConstructionDate(...); // 需要根据建设年字段解析

            // 设置运维单位
            bo.setOperationUnit(props.get权属单());

            // 设置备注
            bo.setRemark(props.get备注());
        }

        // 默认状态为启用
        bo.setStatus("0");

        return bo;
    }

    /**
     * 根据所含管字段判断管网类型。
     */
    private String determinePipelineType(String contained) {
        if (contained == null) {
            return null;
        }
        if (contained.contains("污")) {
            return "sewage"; // 污水管
        } else if (contained.contains("雨")) {
            return "rain"; // 雨水管
        } else if (contained.contains("给")) {
            return "water"; // 给水管
        } else if (contained.contains("燃")) {
            return "gas"; // 燃气管
        } else if (contained.contains("电")) {
            return "electric"; // 电力管
        }
        return "other"; // 其他
    }

    /**
     * 解析管径字符串为数值。
     */
    private Double parsePipeDiameter(String diameter) {
        if (diameter == null || diameter.isEmpty()) {
            return null;
        }
        try {
            // 移除非数字字符
            String numStr = diameter.replaceAll("[^0-9.]", "");
            return numStr.isEmpty() ? null : Double.parseDouble(numStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
