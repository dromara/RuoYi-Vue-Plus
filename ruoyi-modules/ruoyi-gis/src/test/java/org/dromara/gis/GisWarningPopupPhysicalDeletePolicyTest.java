package org.dromara.gis;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisWarningPopup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 报警提示窗物理删除契约测试。
 *
 * <p>提示窗表本次新建即采用<b>物理删除</b>：实体上不得出现 {@code @TableLogic}、不得保留
 * {@code delFlag} 字段，建表语句不得有 {@code del_flag} 列。否则 {@code deleteByIds} 会静默退回
 * {@code UPDATE ... set del_flag = '1'}，表现为「删了还在列表里」——编译与启动期都无感。</p>
 *
 * <p>这里用三条独立断言钉住：源码层面无注解与字段、反射层面字段不存在、
 * MyBatis-Plus 的 {@code TableInfo} 不认为该表有逻辑删除列；再加一条守住两份建表脚本都没有该列。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningPopupPhysicalDeletePolicyTest {

    /** 实体相对仓库根的路径。 */
    private static final String ENTITY =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningPopup.java";

    /** 增量脚本相对仓库根的路径。 */
    private static final String SCRIPT = "script/sql/update/2026-10-10-gis-warning-popup-window.sql";

    /** 全量脚本相对仓库根的路径。 */
    private static final String FULL = "script/sql/gis.sql";

    /**
     * 实体源码不得带逻辑删除注解与字段。
     */
    @Test
    void entityShouldNotDeclareLogicDelete() throws Exception {
        String entity = Files.readString(repositoryRoot().resolve(ENTITY));

        assertThat(entity)
            .as("提示窗为物理删除，实体不得再出现未注释的 @TableLogic")
            .doesNotContainPattern("(?m)^\\s*@TableLogic");
        assertThat(entity)
            .as("提示窗为物理删除，实体不得再声明 delFlag 字段")
            .doesNotContainPattern("(?m)^\\s*private String delFlag;");
    }

    /**
     * 实体不得有 delFlag 字段。
     */
    @Test
    void entityShouldNotHaveDelFlagField() {
        assertThat(GisWarningPopup.class.getDeclaredFields())
            .extracting(Field::getName)
            .doesNotContain("delFlag");
    }

    /**
     * MyBatis-Plus 对该实体不得启用逻辑删除，删除才会发真正的 DELETE。
     */
    @Test
    void mybatisPlusShouldBuildPhysicalDelete() {
        TableInfo tableInfo = TableInfoHelper.initTableInfo(
            new MapperBuilderAssistant(new MybatisConfiguration(), ""), GisWarningPopup.class);

        assertThat(tableInfo).isNotNull();
        assertThat(tableInfo.isWithLogicDelete()).isFalse();
        assertThat(tableInfo.getLogicDeleteSql(true, true)).isEmpty();
    }

    /**
     * 两份建表脚本都不得带 del_flag 列。
     */
    @Test
    void createTableScriptsShouldNotCarryDelFlag() throws Exception {
        String script = popupTable(read(SCRIPT));
        String full = popupTable(read(FULL));

        assertThat(script)
            .as("增量脚本的提示窗建表不得有 del_flag 列")
            .doesNotContain("del_flag");
        assertThat(full)
            .as("全量脚本的提示窗建表不得有 del_flag 列")
            .doesNotContain("del_flag");
    }

    /**
     * 截取提示窗建表片段。
     *
     * @param sql 脚本正文
     * @return 建表片段
     */
    private static String popupTable(String sql) {
        int start = sql.indexOf("create table if not exists gis_warning_popup");
        if (start < 0) {
            start = sql.indexOf("create table gis_warning_popup");
        }
        assertThat(start).as("脚本未找到提示窗建表语句").isGreaterThanOrEqualTo(0);
        int end = sql.indexOf(") engine=innodb", start);
        if (end < 0) {
            end = sql.indexOf(") comment", start);
        }
        return sql.substring(start, end < 0 ? sql.length() : end);
    }

    /**
     * 读取脚本。
     *
     * @param path 相对路径
     * @return 脚本正文
     */
    private static String read(String path) {
        try {
            return Files.readString(repositoryRoot().resolve(path));
        } catch (Exception e) {
            throw new IllegalStateException("读取脚本失败：" + path, e);
        }
    }

    /**
     * 定位仓库根目录。
     *
     * @return 仓库根目录
     */
    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录");
    }


}
