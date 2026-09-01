package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 河道物理删除契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisRiverPhysicalDeletePolicyTest {

    @Test
    void gisRiverShouldNotUseActiveLogicDeleteAnnotation() throws Exception {
        Path root = repositoryRoot();
        String entity = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisRiver.java"
        ));
        // 逻辑删除注解已注释（河道改为物理删除），保留注释以便回退
        assertThat(entity).contains("// @TableLogic");
        // delFlag 字段前不允许存在未注释的 @TableLogic（行首锚定，排除注释行）
        assertThat(entity).doesNotContainPattern("(?m)^\\s*@TableLogic\\R\\s*private String delFlag");
    }

    private Path repositoryRoot() {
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
