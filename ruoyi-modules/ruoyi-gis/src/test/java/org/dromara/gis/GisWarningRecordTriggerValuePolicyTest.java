package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 预警记录「触发值」语义的策略测试。
 *
 * <p>守住一条口径：<b>{@code metric_value} 是首次触发时的读数，写入后不再改写</b>；
 * 报警期间的滚动读数写 {@code latest_metric_value}。</p>
 *
 * <p>为什么必须用策略测试守：这条约束的表现是「某段代码不再做某件事」
 * （不再调用 {@code setMetricValue} 覆盖），行为测试要多装一层 Mapper 才能断言，
 * 而一旦改回覆盖，功能表面照常工作——列表只是悄悄显示末次值，出现
 * 「触发值 678、二级阈值 T2=714」这类低于阈值却标为触发的矛盾行，
 * 只有在运维按列表复核阈值时才会暴露。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningRecordTriggerValuePolicyTest {

    /** 水质报警评估实现相对仓库根的路径。 */
    private static final String IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningServiceImpl.java";

    /** 预警记录实体相对仓库根的路径。 */
    private static final String ENTITY =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRecord.java";

    /** 巡查记录 VO 相对仓库根的路径。 */
    private static final String VO =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRecordVo.java";

    /** 建表脚本相对仓库根的路径。 */
    private static final String SCHEMA = "script/sql/gis.sql";

    /** 增量脚本相对仓库根的路径。 */
    private static final String MIGRATION =
        "script/sql/update/2026-09-22-gis-warning-record-first-trigger-value.sql";

    /**
     * 报警期间的逐点刷新不得覆盖首次触发值。
     *
     * <p>{@code refreshOpenWarning} 只允许滚动更新「最新值」，一旦它再调用
     * {@code setMetricValue}，「触发值」就重新退化为末次读数。</p>
     */
    @Test
    void refreshOpenWarningScrollsLatestValueOnly() {
        String refresh = extract(read(IMPL), "private void refreshOpenWarning(");

        assertThat(refresh)
            .as("必须滚动写入 latestMetricValue")
            .contains("setLatestMetricValue(");
        assertThat(refresh)
            .as("不得覆盖首次触发值 metricValue，否则列表的触发值会漂成末次读数")
            .doesNotContain("setMetricValue(");
        assertThat(refresh)
            .as("最近触发时间与次数仍按既有口径滚动")
            .contains("setLatestTriggerTime(")
            .contains("setTriggerCount(");
    }

    /**
     * 开单时必须同时写入首次触发值与初始最新值。
     *
     * <p>只写 {@code metricValue} 会让「从未被刷新过」的记录（只���发一个点）
     * 的最新值列为空。</p>
     */
    @Test
    void createWarningSeedsBothTriggerAndLatestValue() {
        String create = extract(read(IMPL), "private GisWarningRecord createWarning(");

        assertThat(create)
            .as("开单必须写入首次触发值")
            .contains("record.setMetricValue(");
        assertThat(create)
            .as("开单必须同时播种最新值，否则单点报警的最新值列为空")
            .contains("record.setLatestMetricValue(");
    }

    /**
     * 实体、VO 与建表脚本都要有 latest_metric_value，三者缺一不可。
     *
     * <p>只加实体不加建表 → 运行期 SQL 报未知列；只加建表不加实体 → 该列永远写不进去。</p>
     */
    @Test
    void latestValueColumnExistsInEntityVoAndSchema() {
        assertThat(read(ENTITY))
            .as("实体必须有 latestMetricValue 字段")
            .contains("private String latestMetricValue;");
        assertThat(read(VO))
            .as("VO 必须有 latestMetricValue，否则接口不返回该列")
            .contains("private String latestMetricValue;");

        String schema = read(SCHEMA);
        assertThat(schema)
            .as("建表脚本必须有 latest_metric_value 列")
            .contains("latest_metric_value");
        assertThat(schema)
            .as("metric_value 的注释必须写明是首次触发值，避免后人再当成滚动值")
            .contains("首次触发时的读数");
    }

    /**
     * 增量脚本必须能从历史正文里把首次值捞回来。
     *
     * <p>已上线的记录里 {@code metric_value} 早被覆盖成末次值，首次值只剩在
     * {@code warning_content} 正文的「监测值：」之后；不回填就会出现
     * 「新记录是第一值、老记录是末次值」的两套口径。</p>
     */
    @Test
    void migrationBackfillsFirstValueFromContentAndKeepsTheOldOne() {
        String migration = read(MIGRATION);

        assertThat(migration)
            .as("必须先判列存在再加列，保证可重复执行")
            .contains("information_schema.columns")
            .contains("latest_metric_value");
        assertThat(migration)
            .as("回填来源是正文里的「监测值：」")
            .contains("监测值：");
        assertThat(migration)
            .as("必须把被覆盖的末次值先挪到 latest_metric_value，避免信息丢失")
            .contains("latest_metric_value = metric_value");
        assertThat(migration)
            .as("只处理被刷新过的行，未刷新过的行其 metric_value 本就是首次值")
            .contains("trigger_count > 1");
        assertThat(migration)
            .as("幂等护栏必须是「与正文不等」，不能用 latest_metric_value is null"
                + "——旧版本进程仍在跑时会持续覆盖 metric_value，用空值判定会漏修")
            .contains("collate utf8mb4_general_ci")
            .doesNotContain("and latest_metric_value is null");
        assertThat(migration)
            .as("必须写明部署顺序：旧进程在跑时需在重启后再跑一遍")
            .contains("重启");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 截取某方法的源码片段（含方法签名到首个同级右花括号）。
     *
     * @param source 源码
     * @param signature 方法签名前缀
     * @return 方法片段；未找到时返回空串使断言失败
     */
    private static String extract(String source, String signature) {
        int start = source.indexOf(signature);
        if (start < 0) {
            return "";
        }
        int end = source.indexOf("\n    }", start);
        return end < 0 ? source.substring(start) : source.substring(start, end);
    }

    /**
     * 读取仓库内文件。
     *
     * @param relative 相对仓库根路径
     * @return 文件内容
     */
    private static String read(String relative) {
        Path file = repositoryRoot().resolve(relative);
        assertThat(Files.isRegularFile(file)).as("文件必须存在：%s", relative).isTrue();
        try {
            return Files.readString(file);
        } catch (Exception e) {
            throw new IllegalStateException("读取文件失败: " + relative, e);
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
