package org.dromara.gis.service;

import org.dromara.common.excel.core.ExcelResult;
import org.springframework.transaction.annotation.Transactional;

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
     * 导入Excel解析结果，支持自定义批量入库逻辑。
     *
     * @param importType    导入类型
     * @param fileName      文件名称
     * @param excelResult   Excel解析结果
     * @param batchImporter 批量入库函数
     * @param <T>           导入行类型
     * @return 导入回执
     */
    @Transactional(rollbackFor = Exception.class)
    <T> String importData(
        String importType,
        String fileName,
        ExcelResult<T> excelResult,
        GisExcelBatchImporter<T> batchImporter
    );
}
