package org.dromara.gis.service;

import org.dromara.common.excel.core.ExcelResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

/**
 * GIS Excel导入服务。
 *
 * @author Liu Hao
 */
public interface GisExcelImportService {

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
    @Transactional(rollbackFor = Exception.class)
    <T> String importData(
        String importType,
        String fileName,
        ExcelResult<T> excelResult,
        Function<T, Boolean> importer,
        Function<T, String> rowLabel
    );

    /**
     * 分批导入Excel解析结果。
     *
     * @param importType    导入类型
     * @param fileName      文件名称
     * @param excelResult   Excel解析结果
     * @param batchImporter 批量导入函数
     * @param rowLabel      行标识函数
     * @param batchSize     每批处理数量
     * @param <T>           导入行类型
     * @return 导入回执
     */
    @Transactional(rollbackFor = Exception.class)
    <T> String importBatchData(
        String importType,
        String fileName,
        ExcelResult<T> excelResult,
        Function<List<T>, Boolean> batchImporter,
        Function<T, String> rowLabel,
        int batchSize
    );
}
