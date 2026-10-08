package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水泵启动（PUMP_START）携带延迟关闭时间的SQL契约测试。
 *
 * <p>本次不新增动作码，只扩展既有 PUMP_START 动作配置：请求模板增加可选参数成员占位符，
 * 参数 Schema 声明可选整数下限 0 且不设上限。数据库在本环境不可达，故对增量脚本做静态契约校验。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPumpStartDelayedStopSqlPolicyTest {

    private static final String SCRIPT = "script/sql/update/2026-10-08-gis-pump-start-delayed-stop.sql";

    private String sql() throws Exception {
        return Files.readString(repositoryRoot().resolve(SCRIPT));
    }

    @Test
    void extendsPumpStartTemplateWithOptionalDelayedStopMember() throws Exception {
        String sql = sql();

        assertThat(sql).contains("update gis_device_control_action");
        assertThat(sql).contains("where action_code = 'PUMP_START'");
        assertThat(sql).contains("and adapter_code = 'FBOX_JSON'");
        // 可选成员占位符自带分隔逗号，参数缺失时整段省略，留空不退化成 null
        assertThat(sql).contains(
            "{\"remote_open\":1,{#param.delayed_pump_stop_time}\"flexem_message_id\":\"{uuid}\",\"flexem_timestamp\":{timestamp}}");
        // 参数占位符必须裸露：模板里再加引号会产出双重引号
        assertThat(sql).doesNotContain("\"delayed_pump_stop_time\":\"{param.");
        // flexem 字段继续由模板显式声明，平台不隐式注入
        assertThat(sql).contains("\"flexem_message_id\":\"{uuid}\"", "\"flexem_timestamp\":{timestamp}");
    }

    @Test
    void declaresOptionalIntegerParameterWithZeroLowerBoundAndNoUpperBound() throws Exception {
        String sql = sql();

        assertThat(sql).contains("\"delayed_pump_stop_time\":{\"type\":\"integer\",\"minimum\":0");
        assertThat(sql).contains("\"additionalProperties\":false");
        // 需求确认「最低 0，不限制最长」：不得声明 maximum
        assertThat(sql).doesNotContain("\"maximum\"");
        // 参数可选：不放进 required，留空即不下发该字段
        assertThat(sql).doesNotContain("\"required\"");
    }

    @Test
    void doesNotAddNewActionCodeOrExecutionCommand() throws Exception {
        String sql = sql();

        assertThat(sql).doesNotContain("insert into gis_device_control_action");
        assertThat(sql).doesNotContain("insert into gis_control_command");
        assertThat(sql).doesNotContain("PUMP_START_WITH_DELAY");
        // 仅按唯一键 action_code 更新既有动作，不搬动主键
        assertThat(sql).doesNotContain("action_config_id");
    }

    @Test
    void scriptIsIdempotent() throws Exception {
        String sql = sql();

        assertThat(sql).doesNotContain("insert into");
        assertThat(sql).doesNotContain("delete from");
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
