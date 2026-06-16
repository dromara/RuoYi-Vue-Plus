package org.dromara.gis.service;

import cn.hutool.core.collection.CollUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.core.ExcelResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

/**
 * GIS Excel导入服务。
 *
 * @author Liu Hao
 */
@Service
public class GisExcelImportService {

    private static final String NL = "\n";

    /**
     * 导入Excel解析结果。
     *
     * @param excelResult Excel解析结果
     * @param importer    单行导入函数
     * @param rowLabel    行标识函数
     * @param <T>         导入行类型
     * @return 导入回执
     */
    @Transactional(rollbackFor = Exception.class)
    public <T> String importData(ExcelResult<T> excelResult, Function<T, Boolean> importer, Function<T, String> rowLabel) {
        if (excelResult == null) {
            throw new ServiceException("导入数据不能为空");
        }
        List<String> readErrors = excelResult.getErrorList();
        if (CollUtil.isNotEmpty(readErrors)) {
            throw new ServiceException("读取失败，错误如下：" + NL + StringUtils.join(readErrors, NL));
        }
        List<T> rows = excelResult.getList();
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException("导入数据不能为空");
        }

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
            throw new ServiceException(failureMsg.toString());
        }
        return "恭喜您，数据已全部导入成功！共 " + rows.size() + " 条";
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
