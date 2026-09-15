package org.dromara.gis;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisWarningRule;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 预警规则物理删除契约测试。
 *
 * <p>预警规则从逻辑删除改为物理删除，这条约定只在运行期暴露：
 * 只要实体上重新出现 {@code @TableLogic}，{@code deleteByIds} 就会静默退回 UPDATE，
 * 表现为「删了还在列表里、还在报警」——编译与启动期都无感。因此用三条独立断言把它钉住：
 * 源码里注解保持注释、反射层面确认注解不存在、MyBatis-Plus 的 TableInfo 不认为该表有逻辑删除列。</p>
 *
 * <p>另有一条断言守住升级脚本里最容易漏的一步：把历史 {@code del_flag = '1'} 的行真正删掉。
 * 少了这一步，去掉逻辑删除后这些行会在列表与判定链里「复活」。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningRulePhysicalDeletePolicyTest {

    @Test
    void warningRuleEntityShouldNotUseActiveLogicDeleteAnnotation() throws Exception {
        String entity = Files.readString(repositoryRoot().resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java"
        ));
        // 逻辑删除注解已注释（规则改为物理删除），保留注释以便回退
        assertThat(entity).contains("// @TableLogic");
        // delFlag 字段前不允许存在未注释的 @TableLogic（行首锚定，排除注释行）
        assertThat(entity).doesNotContainPattern("(?m)^\\s*@TableLogic\\R\\s*private String delFlag");
    }

    @Test
    void warningRuleDelFlagFieldShouldNotCarryLogicDeleteAnnotation() throws Exception {
        Field delFlag = GisWarningRule.class.getDeclaredField("delFlag");

        assertThat(delFlag.getAnnotation(TableLogic.class)).isNull();
    }

    /**
     * MyBatis-Plus 对该实体是否启用逻辑删除，直接决定 {@code deleteByIds} 发的是
     * DELETE 还是 UPDATE——这是行为层的判定，比读注解更接近真实结果。
     */
    @Test
    void mybatisPlusShouldBuildPhysicalDeleteForWarningRule() {
        TableInfo tableInfo = TableInfoHelper.initTableInfo(
            new MapperBuilderAssistant(new MybatisConfiguration(), ""), GisWarningRule.class);

        assertThat(tableInfo).isNotNull();
        assertThat(tableInfo.isWithLogicDelete()).isFalse();
        assertThat(tableInfo.getLogicDeleteSql(true, true)).isEmpty();
    }

    @Test
    void upgradeScriptShouldPurgeLegacyLogicallyDeletedRules() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-09-15-gis-warning-rule-physical-delete.sql"
        ));

        assertThat(sql).contains("delete from gis_warning_rule where del_flag = ''1''");
        // 幂等：先判断表与列是否存在，再走 prepare/execute
        assertThat(sql).contains("information_schema.columns");
        assertThat(sql).contains("prepare stmt from @sql", "execute stmt", "deallocate prepare stmt");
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
