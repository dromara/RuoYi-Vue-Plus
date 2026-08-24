package org.dromara.gis.excel.convert;

import lombok.NoArgsConstructor;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.converters.Converter;
import org.apache.fesod.sheet.converters.ReadConverterContext;
import org.apache.fesod.sheet.enums.CellDataTypeEnum;
import org.apache.fesod.sheet.metadata.Cell;
import org.apache.fesod.sheet.metadata.Head;
import org.apache.fesod.sheet.metadata.data.ReadCellData;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.service.support.GisTargetObjectNameResolver;

import java.util.Map;

/**
 * Excel 所属对象名称转ID转换器。
 * <p>
 * “所属对象”列填写对象名称，本转换器读取同一行“所属对象类型”列，
 * 按类型决定查询哪张业务表，再把名称转换为所属对象ID。
 *
 * @author Liu Hao
 */
@NoArgsConstructor
public class GisTargetObjectExcelConverter implements Converter<Long> {

    /**
     * 所属对象类型字段名（GisOutfallBo.targetType）。
     */
    private static final String TARGET_TYPE_FIELD = "targetType";

    private GisTargetObjectNameResolver targetObjectNameResolver;

    /**
     * 构造转换器并注入名称解析服务，供单元测试使用。
     *
     * @param targetObjectNameResolver 名称解析服务
     */
    public GisTargetObjectExcelConverter(GisTargetObjectNameResolver targetObjectNameResolver) {
        this.targetObjectNameResolver = targetObjectNameResolver;
    }

    /**
     * 指定 Java 类型：Long（所属对象ID）。
     *
     * @return Long 类型
     */
    @Override
    public Class<?> supportJavaTypeKey() {
        return Long.class;
    }

    /**
     * 指定 Excel 类型：字符串（所属对象名称）。
     *
     * @return 字符串类型
     */
    @Override
    public CellDataTypeEnum supportExcelTypeKey() {
        return CellDataTypeEnum.STRING;
    }

    /**
     * 【导入】Excel 所属对象名称 → 按所属对象类型查表转换为 ID。
     *
     * @param context 读取转换上下文
     * @return 所属对象ID
     */
    @Override
    public Long convertToJavaData(ReadConverterContext<?> context) {
        ReadCellData<?> cellData = context.getReadCellData();
        // 旧模板可能直接填写对象ID数字，数值单元格无字符串值，按ID透传保持兼容
        if (CellDataTypeEnum.NUMBER.equals(cellData.getType()) && cellData.getNumberValue() != null) {
            return cellData.getNumberValue().longValue();
        }
        String targetName = cellData.getStringValue();
        if (StringUtils.isBlank(targetName)) {
            return null;
        }
        String targetTypeLabel = readSiblingCellValue(context, TARGET_TYPE_FIELD);
        if (StringUtils.isBlank(targetTypeLabel)) {
            throw new ServiceException("所属对象类型为空，无法解析所属对象");
        }
        return resolver().resolveId(targetTypeLabel, targetName);
    }

    /**
     * 读取同一行指定字段对应的单元格值。
     *
     * @param context   读取转换上下文
     * @param fieldName 目标字段名
     * @return 单元格字符串值，不存在时返回 {@code null}
     */
    private String readSiblingCellValue(ReadConverterContext<?> context, String fieldName) {
        AnalysisContext analysisContext = context.getAnalysisContext();
        Map<Integer, Head> headMap = analysisContext.readSheetHolder().getExcelReadHeadProperty().getHeadMap();
        Integer columnIndex = null;
        for (Map.Entry<Integer, Head> entry : headMap.entrySet()) {
            if (fieldName.equals(entry.getValue().getFieldName())) {
                columnIndex = entry.getKey();
                break;
            }
        }
        if (columnIndex == null) {
            return null;
        }
        Cell cell = analysisContext.readRowHolder().getCellMap().get(columnIndex);
        if (cell instanceof ReadCellData<?> readCellData) {
            return readCellData.getStringValue();
        }
        return null;
    }

    /**
     * 获取所属对象名称解析服务。
     *
     * @return 名称解析服务
     */
    private GisTargetObjectNameResolver resolver() {
        if (targetObjectNameResolver == null) {
            targetObjectNameResolver = SpringUtils.getBean(GisTargetObjectNameResolver.class);
        }
        return targetObjectNameResolver;
    }
}
