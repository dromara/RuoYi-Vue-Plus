package org.dromara.system;

import com.baomidou.mybatisplus.annotation.TableField;
import org.dromara.system.domain.SysBusinessCodeSegment;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 系统业务编码规则策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class SysBusinessCodeRulePolicyTest {

    @Test
    void segmentSeparatorUsesNonKeywordDatabaseColumn() throws Exception {
        Field separator = SysBusinessCodeSegment.class.getDeclaredField("separator");
        TableField tableField = separator.getAnnotation(TableField.class);

        assertThat(tableField).isNotNull();
        assertThat(tableField.value()).isEqualTo("cur_separator");
    }

    @Test
    void systemExtSqlAvoidsSeparatorKeywordColumn() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/system_ext.sql"));

        assertThat(sql).contains("cur_separator");
        assertThat(sql).doesNotContain("\n    separator        varchar(8)");
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/system_ext.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/system_ext.sql");
    }
}
