package org.dromara.gis;

import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.exception.ExcelDataConvertException;
import org.apache.fesod.sheet.metadata.data.ReadCellData;
import org.apache.fesod.sheet.metadata.property.ExcelContentProperty;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.excel.core.DefaultExcelListener;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * GIS 排口 Excel 导入契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOutfallExcelImportPolicyTest {

    @Test
    void outfallBoConvertsTargetObjectNameByTypeToId() throws IOException {
        String source = read("src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java");

        assertThat(source)
            .contains("@ExcelProperty(value = \"所属对象类型\", converter = ExcelDictConvert.class)")
            .contains("@ExcelDictFormat(dictType = \"gis_device_bind_target_type\")")
            .contains("converter = GisTargetObjectExcelConverter.class");
    }

    @Test
    void outfallImportEndpointMatchesByCodeAndOverwritesExisting() throws IOException {
        String source = read("src/main/java/org/dromara/gis/controller/GisOutfallController.java");

        assertThat(source)
            .contains("ExcelBuilder.read(file.getInputStream(), GisOutfallBo.class)")
            .contains("outfallService::importByBo")
            .contains(".failFast(false)");
    }

    @Test
    void outfallVoExportConvertsDictFieldsToLabels() throws IOException {
        String source = read("src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java");

        assertThat(source)
            .contains("@ExcelProperty(value = \"所属对象类型\", converter = ExcelDictConvert.class)")
            .contains("@ExcelDictFormat(dictType = \"gis_device_bind_target_type\")")
            .contains("@ExcelProperty(value = \"排口类型\", converter = ExcelDictConvert.class)")
            .contains("@ExcelDictFormat(dictType = \"gis_outfall_type\")")
            .contains("@ExcelProperty(value = \"排放类型\", converter = ExcelDictConvert.class)")
            .contains("@ExcelDictFormat(dictType = \"gis_outfall_discharge_type\")")
            .contains("@ExcelProperty(value = \"状态\", converter = ExcelDictConvert.class)")
            .contains("@ExcelDictFormat(dictType = \"gis_common_status\")");
    }

    @Test
    void excelConvertErrorSurfacesUnderlyingReason() throws Exception {
        DefaultExcelListener<Object> listener = new DefaultExcelListener<>(false, false);
        ExcelDataConvertException exception = new ExcelDataConvertException(
            3, 4, new ReadCellData<>("某某公司"), new ExcelContentProperty(),
            "Convert data STRING to String error", new ServiceException("排水户不存在：某某公司")
        );

        listener.onException(exception, mock(AnalysisContext.class));

        assertThat(listener.getExcelResult().getErrorList())
            .containsExactly("第4行-第5列-表头: 解析异常：排水户不存在：某某公司<br/>");
    }

    private String read(String relativePath) throws IOException {
        return Files.readString(Path.of("").toAbsolutePath().resolve(relativePath));
    }
}
