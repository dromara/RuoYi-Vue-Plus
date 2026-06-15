package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS VO 日期时间字段类型约束测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisVoDateTimeTypePolicyTest {

    @Test
    void gisVoAuditTimeFieldsUseLocalDateTime() throws IOException {
        Path moduleRoot = Path.of("").toAbsolutePath();
        Path voRoot = moduleRoot.resolve("src/main/java/org/dromara/gis/domain/vo");

        List<Path> files = Files.walk(voRoot)
            .filter(Files::isRegularFile)
            .filter(path -> path.toString().endsWith("Vo.java"))
            .toList();

        List<String> offenders = files.stream()
            .filter(this::usesDateForAuditTimeFields)
            .map(voRoot::relativize)
            .map(Path::toString)
            .toList();

        assertThat(offenders).isEmpty();
    }

    private boolean usesDateForAuditTimeFields(Path path) {
        try {
            String content = Files.readString(path);
            return content.contains("import java.util.Date;")
                && (content.contains("private Date createTime;")
                    || content.contains("private Date updateTime;"));
        } catch (IOException e) {
            throw new IllegalStateException("读取文件失败: " + path, e);
        }
    }
}
