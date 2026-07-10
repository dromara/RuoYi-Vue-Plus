package org.dromara.gis.service.impl;

import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.gis.enums.GisImportResultStatusEnum;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.gis.service.GisExcelBatchImporter;
import org.dromara.gis.service.GisExcelImportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

/**
 * GIS Excel导入服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisExcelImportServiceImpl implements GisExcelImportService {

    private static final String NL = "\n";

    private final GisAuditLogService auditLogService;

    /**
     * 导入Excel解析结果。
     *
     * @param importType  导入类型
     * @param fileName    文件名称
     * @param excelResult Excel解析结果
     * @param importer    单行导入函数
     * @param rowLabel    行标识函数
     * @param <T>         导入行类型
     * @return 导入回执
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public <T> String importData(
        String importType,
        String fileName,
        ExcelResult<T> excelResult,
        Function<T, Boolean> importer,
        Function<T, String> rowLabel
    ) {
        List<T> rows = validateRows(importType, fileName, excelResult);
        StringBuilder failureMsg = new StringBuilder();
        int failureNum = 0;
        for (int i = 0; i < rows.size(); i++) {
            T row = rows.get(i);
            try {
                Boolean imported = importer.apply(row);
                if (!Boolean.TRUE.equals(imported)) {
                    failureNum++;
                    appendFailure(failureMsg, failureNum, i, row, rowLabel, "写入失败");
                }
            } catch (Exception e) {
                failureNum++;
                appendFailure(failureMsg, failureNum, i, row, rowLabel, e.getMessage());
            }
        }
        if (failureNum > 0) {
            failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据未写入，错误如下：");
            String message = failureMsg.toString();
            auditLogService.recordImport(importType, fileName, rows.size(), 0, failureNum, GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        String message = "恭喜您，数据已全部导入成功！共 " + rows.size() + " 条";
        auditLogService.recordImport(importType, fileName, rows.size(), rows.size(), 0, GisImportResultStatusEnum.SUCCESS.getCode(), message);
        return message;
    }

    /**
     * 导入Excel解析结果，支持自定义批量入库逻辑。
     *
     * @param importType    导入类型
     * @param fileName      文件名称
     * @param excelResult   Excel解析结果
     * @param batchImporter 批量入库函数
     * @param <T>           导入行类型
     * @return 导入回执
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public <T> String importData(
        String importType,
        String fileName,
        ExcelResult<T> excelResult,
        GisExcelBatchImporter<T> batchImporter
    ) {
        List<T> rows = validateRows(importType, fileName, excelResult);
        try {
            Boolean imported = batchImporter.importRows(rows);
            if (!Boolean.TRUE.equals(imported)) {
                throw new ServiceException("写入失败");
            }
        } catch (Exception e) {
            String message = "很抱歉，导入失败！共 " + rows.size() + " 条数据未写入，错误如下：" + NL
                + "1、批量入库失败：" + StringUtils.blankToDefault(e.getMessage(), "未知错误");
            auditLogService.recordImport(importType, fileName, rows.size(), 0, rows.size(), GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        String message = "恭喜您，数据已全部导入成功！共 " + rows.size() + " 条";
        auditLogService.recordImport(importType, fileName, rows.size(), rows.size(), 0, GisImportResultStatusEnum.SUCCESS.getCode(), message);
        return message;
    }

    /**
     * 校验Excel解析结果并返回导入行列表。
     *
     * @param importType  导入类型
     * @param fileName    文件名称
     * @param excelResult Excel解析结果
     * @param <T>         导入行类型
     * @return 导入行列表
     */
    private <T> List<T> validateRows(String importType, String fileName, ExcelResult<T> excelResult) {
        if (excelResult == null) {
            auditLogService.recordImport(importType, fileName, 0, 0, 0, GisImportResultStatusEnum.FAIL.getCode(), "导入数据不能为空");
            throw new ServiceException("导入数据不能为空");
        }
        List<String> readErrors = excelResult.getErrorList();
        if (CollUtil.isNotEmpty(readErrors)) {
            int totalCount = CollUtil.emptyIfNull(excelResult.getList()).size();
            String message = "读取失败，错误如下：" + NL + StringUtils.join(readErrors, NL);
            auditLogService.recordImport(importType, fileName, totalCount, 0, readErrors.size(), GisImportResultStatusEnum.FAIL.getCode(), message);
            throw new ServiceException(message);
        }
        List<T> rows = excelResult.getList();
        if (CollUtil.isEmpty(rows)) {
            auditLogService.recordImport(importType, fileName, 0, 0, 0, GisImportResultStatusEnum.FAIL.getCode(), "导入数据不能为空");
            throw new ServiceException("导入数据不能为空");
        }
        return rows;
    }

    /**
     * 追加单行导入失败信息。
     *
     * @param failureMsg 失败消息
     * @param failureNum 失败序号
     * @param rowIndex   数据行下标
     * @param row        数据行
     * @param rowLabel   行标识函数
     * @param reason     失败原因
     * @param <T>        导入行类型
     */
    private <T> void appendFailure(
        StringBuilder failureMsg,
        int failureNum,
        int rowIndex,
        T row,
        Function<T, String> rowLabel,
        String reason
    ) {
        String label = rowLabel == null ? null : rowLabel.apply(row);
        String rowDesc = "第" + (rowIndex + 2) + "行";
        if (StringUtils.isNotBlank(label)) {
            rowDesc += "[" + label + "]";
        }
        failureMsg.append(NL)
            .append(failureNum)
            .append("、")
            .append(rowDesc)
            .append("导入失败：")
            .append(StringUtils.blankToDefault(reason, "未知错误"));
    }
}
