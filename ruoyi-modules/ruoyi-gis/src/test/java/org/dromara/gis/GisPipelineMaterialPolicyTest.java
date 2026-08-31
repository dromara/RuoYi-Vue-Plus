package org.dromara.gis;

import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisPipelineMaterialEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS管网管材字典策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineMaterialPolicyTest {

    private static final String DICT_TYPE = "gis_pipeline_material";

    @Test
    void pipelineMaterialHasDedicatedDictionaryEnum() {
        var codes = Arrays.stream(GisPipelineMaterialEnum.values())
            .map(GisPipelineMaterialEnum::getCode)
            .toList();

        assertThat(codes).containsExactly("PVC", "HDPE", "砼", "波纹管", "钢", "PE", "砖石", "玻璃钢",
            "铸铁", "铁", "拖拉管", "方渠", "渠", "空管");
        assertThat(Arrays.stream(GisPipelineMaterialEnum.values()).map(GisPipelineMaterialEnum::getInfo).toList())
            .containsExactlyElementsOf(codes);
    }

    @Test
    void pipelineMaterialExcelFieldsUseDictionaryConvert() throws NoSuchFieldException {
        assertPipelineMaterialExcelDict(GisPipelineVo.class);
        assertPipelineMaterialExcelDict(GisPipelineBo.class);
    }

    @Test
    void gisSqlInitializesPipelineMaterialDictionary() throws IOException {
        var sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("'gis_pipeline_material'");
        assertThat(sql).contains("'GIS管材', 'gis_pipeline_material'");
        for (String value : Arrays.asList("PVC", "HDPE", "砼", "波纹管", "钢", "PE", "砖石", "玻璃钢")) {
            assertThat(sql).contains("'" + value + "', '" + value + "', 'gis_pipeline_material'");
        }
    }

    private static void assertPipelineMaterialExcelDict(Class<?> clazz) throws NoSuchFieldException {
        var field = clazz.getDeclaredField("pipeMaterial");
        var excelProperty = field.getAnnotation(ExcelProperty.class);
        var dictFormat = field.getAnnotation(ExcelDictFormat.class);

        assertThat(excelProperty).isNotNull();
        assertThat(excelProperty.converter()).isEqualTo(ExcelDictConvert.class);
        assertThat(dictFormat).isNotNull();
        assertThat(dictFormat.dictType()).isEqualTo(DICT_TYPE);
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
