package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水泵延迟关闭时间控制动作SQL契约测试。
 *
 * <p>数据库在本环境不可达（沙箱网络限制），因此对增量脚本做静态契约校验：
 * 三处代码缺口对应的配置必须齐全，且脚本必须可重复执行。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPumpDelayedStopControlSqlPolicyTest {

    private static final String SCRIPT = "script/sql/update/2026-09-22-gis-pump-delayed-stop-control.sql";

    private String sql() throws Exception {
        return Files.readString(repositoryRoot().resolve(SCRIPT));
    }

    @Test
    void actionIsConfiguredWithIntegerRangeAndParameterInterpolation() throws Exception {
        String sql = sql();

        assertThat(sql).contains("PUMP_SET_DELAYED_STOP", "设置水泵延迟关闭时间", "FBOX_JSON");
        assertThat(sql).contains("'PUMP_STATION'", "'FLEXEM'", "'FBOX_PUMP'");
        // 参数占位符必须是裸的：模板中再加引号会产出双重引号
        assertThat(sql).contains("\"delayed_pump_stop_time\":{param.delayed_pump_stop_time}");
        assertThat(sql).doesNotContain("\"delayed_pump_stop_time\":\"{param.");
        // flexem 字段由模板显式声明，平台不隐式注入
        assertThat(sql).contains("\"flexem_message_id\":\"{uuid}\"", "\"flexem_timestamp\":{timestamp}");
        // 取值范围与类型
        assertThat(sql).contains("\"type\":\"integer\"", "\"minimum\":0", "\"maximum\":120");
        assertThat(sql).contains("\"required\":[\"delayed_pump_stop_time\"]");
        assertThat(sql).contains("\"additionalProperties\":false");
        // 写值动作不进入状态确认第二阶段：state_confirmation_required='1'（不需要）且适配器编码为空
        assertThat(sql).contains("'1', null, null, '0',");
    }

    @Test
    void executionCommandsAreSeededForBothPumpDevicesAsPassed() throws Exception {
        String sql = sql();

        assertThat(sql).contains("insert into gis_control_command");
        assertThat(sql).contains("'PASSED'");
        // 两台存量水泵设备的 device_id
        assertThat(sql).contains("1762550000000000103", "1762550000000000104");
        assertThat(sql).contains("CTRL_PUMP_DELAYED_STOP_1", "CTRL_PUMP_DELAYED_STOP_2");
    }

    @Test
    void scriptIsIdempotentAndDoesNotMoveExistingActionConfigIds() throws Exception {
        String sql = sql();

        assertThat(countOf(sql, "on duplicate key update")).isGreaterThanOrEqualTo(2);
        assertThat(sql).contains("where not exists");
        // 指标判重按来源字段而非指标编码，避免与页面手工创建的编码不同而重复插入
        assertThat(sql).contains("and source_field = 'delayed_pump_stop_time'");
    }

    @Test
    void readAndWriteChannelsStaySeparate() throws Exception {
        String sql = sql();

        // 指标配置（读通道）与动作配置（写通道）并存，互不替代
        assertThat(sql).contains("insert into gis_device_metric_config");
        assertThat(sql).contains("insert into gis_device_control_action");
        assertThat(sql).contains("PUMP_DELAYED_STOP_TIME");
    }

    private int countOf(String source, String token) {
        int count = 0;
        int index = source.indexOf(token);
        while (index >= 0) {
            count++;
            index = source.indexOf(token, index + token.length());
        }
        return count;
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
