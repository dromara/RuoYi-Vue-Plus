package org.dromara.gis.excel.convert;

import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.converters.ReadConverterContext;
import org.apache.fesod.sheet.metadata.Head;
import org.apache.fesod.sheet.metadata.data.ReadCellData;
import org.apache.fesod.sheet.metadata.property.ExcelContentProperty;
import org.apache.fesod.sheet.read.metadata.property.ExcelReadHeadProperty;
import org.apache.fesod.sheet.read.metadata.holder.ReadRowHolder;
import org.apache.fesod.sheet.read.metadata.holder.ReadSheetHolder;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.service.support.GisTargetObjectNameResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS 排口所属对象名称转ID Excel 转换器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTargetObjectExcelConverterTest {

    private static final int TARGET_TYPE_COLUMN = 3;
    private static final int TARGET_ID_COLUMN = 4;

    private final GisTargetObjectNameResolver resolver = mock(GisTargetObjectNameResolver.class);
    private final AnalysisContext analysisContext = mock(AnalysisContext.class);

    private GisTargetObjectExcelConverter converter;

    @BeforeEach
    void setUp() {
        converter = new GisTargetObjectExcelConverter(resolver);
        ExcelReadHeadProperty headProperty = mock(ExcelReadHeadProperty.class);
        when(headProperty.getHeadMap()).thenReturn(Map.of(
            TARGET_TYPE_COLUMN, new Head(TARGET_TYPE_COLUMN, null, "targetType", List.of("所属对象类型"), true, false),
            TARGET_ID_COLUMN, new Head(TARGET_ID_COLUMN, null, "targetId", List.of("所属对象"), true, false)
        ));
        ReadSheetHolder sheetHolder = mock(ReadSheetHolder.class);
        when(sheetHolder.getExcelReadHeadProperty()).thenReturn(headProperty);
        when(analysisContext.readSheetHolder()).thenReturn(sheetHolder);
        ReadRowHolder rowHolder = mock(ReadRowHolder.class);
        when(rowHolder.getCellMap()).thenReturn(Map.of(
            TARGET_TYPE_COLUMN, new ReadCellData<>("排水户"),
            TARGET_ID_COLUMN, new ReadCellData<>("某某公司")
        ));
        when(analysisContext.readRowHolder()).thenReturn(rowHolder);
    }

    @Test
    void convertsNameToIdBySiblingTargetType() {
        when(resolver.resolveId("排水户", "某某公司")).thenReturn(9L);

        Long id = converter.convertToJavaData(context("某某公司"));

        assertThat(id).isEqualTo(9L);
        verify(resolver).resolveId("排水户", "某某公司");
    }

    @Test
    void returnsNullWhenNameBlank() {
        Long id = converter.convertToJavaData(context("  "));

        assertThat(id).isNull();
        verify(resolver, never()).resolveId(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void passesThroughNumericLegacyId() {
        ReadConverterContext<?> numericContext = new ReadConverterContext<>(
            new ReadCellData<>(new BigDecimal("123")),
            new ExcelContentProperty(),
            analysisContext
        );

        Long id = converter.convertToJavaData(numericContext);

        assertThat(id).isEqualTo(123L);
        verify(resolver, never()).resolveId(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void throwsWhenTargetTypeCellMissing() {
        ReadSheetHolder sheetHolder = mock(ReadSheetHolder.class);
        ExcelReadHeadProperty headProperty = mock(ExcelReadHeadProperty.class);
        when(headProperty.getHeadMap()).thenReturn(Map.of(
            TARGET_ID_COLUMN, new Head(TARGET_ID_COLUMN, null, "targetId", List.of("所属对象"), true, false)
        ));
        when(sheetHolder.getExcelReadHeadProperty()).thenReturn(headProperty);
        when(analysisContext.readSheetHolder()).thenReturn(sheetHolder);

        assertThatThrownBy(() -> converter.convertToJavaData(context("某某公司")))
            .isInstanceOf(ServiceException.class)
            .hasMessage("所属对象类型为空，无法解析所属对象");
    }

    @Test
    void throwsWhenTargetObjectNotFound() {
        when(resolver.resolveId("排水户", "不存在排水户"))
            .thenThrow(new ServiceException("排水户不存在：不存在排水户"));

        assertThatThrownBy(() -> converter.convertToJavaData(context("不存在排水户")))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户不存在：不存在排水户");
    }

    private ReadConverterContext<?> context(String targetName) {
        return new ReadConverterContext<>(
            new ReadCellData<>(targetName),
            new ExcelContentProperty(),
            analysisContext
        );
    }
}
