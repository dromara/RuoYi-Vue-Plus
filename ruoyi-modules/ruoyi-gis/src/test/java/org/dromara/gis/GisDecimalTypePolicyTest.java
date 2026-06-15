package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 小数字段类型约束测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDecimalTypePolicyTest {

    @Test
    void gisBusinessModelsAvoidBigDecimalForNonFinancialDecimals() throws IOException {
        Path moduleRoot = Path.of("").toAbsolutePath();
        Path sourceRoot = moduleRoot.resolve("src/main/java/org/dromara/gis");

        List<Path> files = Files.walk(sourceRoot)
            .filter(Files::isRegularFile)
            .filter(path -> path.toString().endsWith(".java"))
            .toList();

        List<String> offenders = files.stream()
            .filter(path -> contains(path, "BigDecimal"))
            .map(sourceRoot::relativize)
            .map(Path::toString)
            .toList();

        assertThat(offenders).isEmpty();
    }

    @Test
    void gisSqlAvoidsDecimalColumnsForNonFinancialDecimals() throws IOException {
        Path repositoryRoot = Path.of("").toAbsolutePath().getParent().getParent();
        Path gisSql = repositoryRoot.resolve("script/sql/gis.sql");

        assertThat(Files.readString(gisSql).toLowerCase()).doesNotContain("decimal");
    }

    private boolean contains(Path path, String keyword) {
        try {
            return Files.readString(path).contains(keyword);
        } catch (IOException e) {
            throw new IllegalStateException("读取文件失败: " + path, e);
        }
    }
}
