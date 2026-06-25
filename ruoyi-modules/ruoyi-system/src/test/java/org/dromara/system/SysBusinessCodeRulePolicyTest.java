package org.dromara.system;

import com.baomidou.mybatisplus.annotation.TableField;
import org.dromara.system.domain.SysBusinessCodeSegment;
import org.dromara.system.domain.bo.SysBusinessCodeSegmentBo;
import org.dromara.system.domain.vo.SysBusinessCodeSegmentVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 系统业务编码规则策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class SysBusinessCodeRulePolicyTest {

    @Test
    void segmentModelsExposeCurSeparatorFieldWithoutTableFieldOverride() throws Exception {
        Field curSeparator = SysBusinessCodeSegment.class.getDeclaredField("curSeparator");

        assertThat(curSeparator.getType()).isEqualTo(String.class);
        assertThat(curSeparator.getAnnotation(TableField.class)).isNull();
        assertThat(SysBusinessCodeSegmentBo.class.getDeclaredField("curSeparator").getType()).isEqualTo(String.class);
        assertThat(SysBusinessCodeSegmentVo.class.getDeclaredField("curSeparator").getType()).isEqualTo(String.class);
        assertThatThrownBy(() -> SysBusinessCodeSegment.class.getDeclaredField("separator"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> SysBusinessCodeSegmentBo.class.getDeclaredField("separator"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> SysBusinessCodeSegmentVo.class.getDeclaredField("separator"))
            .isInstanceOf(NoSuchFieldException.class);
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
