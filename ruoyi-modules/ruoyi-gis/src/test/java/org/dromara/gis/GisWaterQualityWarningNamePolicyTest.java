package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警规则命名的策略测试。
 *
 * <p>规则名直接作为预警标题写入 {@code gis_warning_record.warning_title}，
 * 是运维在报警列表里唯一能看到的区分信息。命名失范的具体后果：</p>
 *
 * <ul>
 *   <li><b>重名</b>：两条规则产出的报警在列表里长得一模一样，无法判断是哪条触发的，
 *       也没法据此反查规则配置。</li>
 *   <li><b>缺指标前缀</b>：COD 与电导率的同名规则混在一起，现场无法判断该去看哪个指标。</li>
 *   <li><b>缺级别语义</b>：一/二/三级在同一指标下的处置优先级不同，
 *       只看「水质异常」无法决定先处理哪条。</li>
 * </ul>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningNamePolicyTest {

    /** 规则种子脚本相对仓库根的路径。 */
    private static final String RULES_SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql";

    /**
     * 解析 {@code select} 列表中的规则编码与规则名。
     *
     * <p>分组依次为规则编码、规则名、指标编码、条件类型。</p>
     */
    private static final Pattern RULE_NAME_ROW = Pattern.compile(
        "select\\s+\\d+,\\s*'([a-z0-9_]+)',\\s*'([^']*)',\\s*'METRIC_DATA',\\s*'([A-Z_]+)',\\s*'([A-Z0-9_]+)'");

    /** 两种指标的展示名。 */
    private static final Map<String, String> METRIC_LABELS = Map.of(
        "COD", "COD",
        "CONDUCTIVITY", "电导率");

    /** 报警类型的期望关键词：条件类型 → 名称应包含的类型词。 */
    private static final Map<String, String> TYPE_KEYWORDS = Map.of(
        "WATER_LEVEL_ABNORMAL", "水位异常",
        "DEVICE_VALUE_ABNORMAL", "设备异常",
        "SEVERE_EXCEED", "三级严重超标",
        "LEVEL2_BREACH", "二级破阈",
        "RISING_RISK", "持续上涨风险",
        "DIRECT_BREACH", "超阈值");

    /** 跨指标的水位异常规则编码。 */
    private static final String CROSS_METRIC_RULE = "wq_water_level_abnormal";

    /**
     * 规则名必须唯一，且包含指标前缀与报警类型词。
     */
    @Test
    void ruleNamesCarryMetricAndAlarmTypeAndAreUnique() {
        List<RuleRow> rows = parseRows();

        assertThat(rows).as("应解析出 11 条规则").hasSize(11);
        assertThat(rows.stream().map(RuleRow::name).toList())
            .as("规则名不得重复——重名会让报警列表无法区分触发源")
            .doesNotHaveDuplicates();
        rows.forEach(row -> {
            // 水位异常同时判定两个指标，冠以单一指标名会误导现场只看一个指标，
            // 其命名由 crossMetricRuleIsNotPrefixedWithASingleMetric 单独守住
            if (CROSS_METRIC_RULE.equals(row.code())) {
                return;
            }
            String metricLabel = METRIC_LABELS.get(row.metricCode());
            assertThat(metricLabel)
                .as("规则 %s 使用了未预期的指标编码 %s", row.code(), row.metricCode())
                .isNotNull();
            assertThat(row.name())
                .as("规则 %s 的名称缺少指标前缀「%s」", row.code(), metricLabel)
                .startsWith(metricLabel);
        });
    }

    /**
     * 名称里的报警类型词必须与该规则的条件类型一致。
     */
    @Test
    void ruleNameTypeKeywordMatchesConditionType() {
        List<RuleRow> rows = parseRows();

        rows.forEach(row -> {
            String keyword = TYPE_KEYWORDS.get(row.conditionType());
            assertThat(keyword)
                .as("条件类型 %s 缺少约定的类型关键词", row.conditionType())
                .isNotNull();
            assertThat(row.name())
                .as("规则 %s 的名称应包含类型词「%s」", row.code(), keyword)
                .contains(keyword);
        });
    }

    /**
     * 跨指标的水位异常规则不带单一指标前缀。
     *
     * <p>它同时判定 COD 与电导率，冠以任一指标名都会误导现场去只看一个指标。
     * 引擎侧以 {@code state_key = WATER_LEVEL_ABNORMAL} 识别它，与 {@code metric_code} 无关。</p>
     */
    @Test
    void crossMetricRuleIsNotPrefixedWithASingleMetric() {
        String name = parseRows().stream()
            .filter(row -> CROSS_METRIC_RULE.equals(row.code()))
            .map(RuleRow::name)
            .findFirst()
            .orElse(null);

        assertThat(name).isEqualTo("水位异常报警");
    }

    /**
     * 同一指标下的规则名必须互不相同，且规则数与总表一致。
     *
     * <p>COD 有 6 条、电导率有 5 条：水位异常是跨指标规则，但规则行必须落一个
     * {@code metric_code} 才能被状态表索引，统一取 COD（该判定的左值指标），
     * 因此它计数在 COD 下。少一条或多一条都说明种子数据与总表脱节。</p>
     */
    @Test
    void namesAreDistinctWithinEachMetric() {
        Map<String, List<String>> byMetric = new LinkedHashMap<>();
        parseRows().forEach(row -> byMetric
            .computeIfAbsent(row.metricCode(), key -> new ArrayList<>())
            .add(row.name()));

        assertThat(byMetric).containsOnlyKeys("COD", "CONDUCTIVITY");
        byMetric.forEach((metric, names) -> assertThat(names)
            .as("指标 %s 下的规则名不得重复", metric)
            .doesNotHaveDuplicates());
        assertThat(byMetric.get("COD"))
            .as("COD 应有 6 条规则：水位异常 + 设备异常/三级/二级/持续上涨/超阈值")
            .hasSize(6);
        assertThat(byMetric.get("CONDUCTIVITY"))
            .as("电导率应有 5 条规则：设备异常/三级/二级/持续上涨/超阈值")
            .hasSize(5);
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 逐行解析脚本中的规则 insert。
     *
     * @return 规则行列表
     */
    private static List<RuleRow> parseRows() {
        String sql = read().lines()
            .filter(line -> !line.stripLeading().startsWith("--"))
            .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
            .toString();
        List<RuleRow> rows = new ArrayList<>();
        Matcher matcher = RULE_NAME_ROW.matcher(sql);
        while (matcher.find()) {
            rows.add(new RuleRow(matcher.group(1), matcher.group(2), matcher.group(3), matcher.group(4)));
        }
        return rows;
    }

    /**
     * 规则行。
     *
     * @param code 规则编码
     * @param name 规则名
     * @param metricCode 指标编码
     * @param conditionType 条件类型
     */
    private record RuleRow(String code, String name, String metricCode, String conditionType) {
    }

    /**
     * 读取规则种子脚本。
     *
     * @return 脚本内容
     */
    private static String read() {
        Path script = repositoryRoot().resolve(RULES_SCRIPT);
        assertThat(Files.isRegularFile(script)).as("脚本必须存在：%s", RULES_SCRIPT).isTrue();
        try {
            return Files.readString(script);
        } catch (Exception e) {
            throw new IllegalStateException("读取脚本失败: " + RULES_SCRIPT, e);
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
