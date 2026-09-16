package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警规则命名的策略测试。
 *
 * <p>规则名直接作为预警标题写入 {@code gis_warning_record.warning_title}，
 * 是运维在报警列表里唯一能看到的区分信息。命名规范为「<b>【级别】+ 指标 + 类型</b>」：</p>
 *
 * <pre>
 *   【三级风险】COD超标
 *   【二级风险】电导率破阈
 *   【一级风险】COD持续上涨
 *   【重视】COD设备健康情况
 * </pre>
 *
 * <p>级别前置的原因：同一指标下的一/二/三级报警处置优先级不同，
 * 原命名把级别埋在名称中段（「三级严重超标」）或不体现，
 * 报警列表里无法一眼分出该先处理哪条。</p>
 *
 * <p>规范失范的具体后果：</p>
 *
 * <ul>
 *   <li><b>重名</b>：两条规则产出的报警在列表里长得一模一样，无法判断是哪条触发的，
 *       也没法据此反查规则配置。</li>
 *   <li><b>缺指标名</b>：COD 与电导率的同名规则混在一起，现场无法判断该去看哪个指标。</li>
 *   <li><b>缺级别语义</b>：只看「水质异常」无法决定先处理哪条；
 *       前缀里的级别词与规则自身 {@code warning_level} 不一致时，更是直接误导处置优先级。</li>
 * </ul>
 *
 * <p>两个刻意的例外：</p>
 *
 * <ul>
 *   <li><b>水位较低</b>（{@code wq_water_level_abnormal}）：跨指标判定——COD 与电导率同时贴底，
 *       冠以任一指标名都会误导现场只去看一个指标，故既不带指标名也不带风险前缀。</li>
 *   <li><b>超阈值报警</b>（{@code wq_*_direct_breach}）：处于停用状态的旧规范规则，
 *       改名未涉及，保持「指标 + 类型」形态。</li>
 * </ul>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningNamePolicyTest {

    /** 规则种子脚本相对仓库根的路径。 */
    private static final String RULES_SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql";

    /** 改名脚本相对仓库根的路径——把已落库环境的规则名更新为新命名。 */
    private static final String RENAME_SCRIPT = "script/sql/update/2026-09-16-rename-water-quality-warning-rules.sql";

    /**
     * 解析 {@code select} 列表中的规则编码、规则名、指标编码、条件类型与告警级别。
     *
     * <p>分组依次为规则编码、规则名、指标编码、条件类型、告警级别。
     * 告警级别在规则行的第三段（首个字段行），与条件类型之间隔着
     * {@code threshold_value / threshold_multiplier / confirm_points / recover_points}，
     * 故用 {@code [\s\S]*?} 非贪婪跨行取到最近的 {@code 'LEVEL_x', 'WATER_QUALITY'}。</p>
     */
    private static final Pattern RULE_NAME_ROW = Pattern.compile(
        "select\\s+\\d+,\\s*'([a-z0-9_]+)',\\s*'([^']*)',\\s*'METRIC_DATA',\\s*'([A-Z_]+)',\\s*'([A-Z0-9_]+)',"
            + "[\\s\\S]*?'(LEVEL_[0-9])',\\s*'WATER_QUALITY'");

    /**
     * 解析改名脚本映射表里的规则编码与新名称。
     *
     * <p>映射表以 {@code select '<code>' as rule_code, '<name>' as rule_name} 起头，
     * 后续用 {@code union all select '<code>', '<name>'} 续行（只有第一行带 {@code as} 别名）。
     * 要求行首有 {@code select} 是为了排除脚本末尾核验用的 {@code in (...)} 编码列表。</p>
     */
    private static final Pattern RENAME_ROW = Pattern.compile(
        "select\\s+'([a-z0-9_]+)'\\s*(?:as rule_code)?\\s*,\\s*'([^']*)'");

    /** 两种指标的展示名。 */
    private static final Map<String, String> METRIC_LABELS = Map.of(
        "COD", "COD",
        "CONDUCTIVITY", "电导率");

    /** 告警级别 → 风险前缀里的级别词。 */
    private static final Map<String, String> LEVEL_WORD = Map.of(
        "LEVEL_1", "一级",
        "LEVEL_2", "二级",
        "LEVEL_3", "三级");

    /** 设备异常类的固定前缀：设备不可信，与水质超标的级别语义无关。 */
    private static final String DEVICE_HEALTH_PREFIX = "【重视】";

    /** 设备异常条件类型。 */
    private static final String DEVICE_ABNORMAL = "DEVICE_VALUE_ABNORMAL";

    /** 不适用的条件类型必须显式登记的前缀，防止新增条件类型时静默漏检。 */
    private static final Set<String> PREFIX_EXEMPT_CONDITION_TYPES = Set.of(
        "WATER_LEVEL_ABNORMAL", "DIRECT_BREACH");

    /** 跨指标的水位较低规则编码。 */
    private static final String CROSS_METRIC_RULE = "wq_water_level_abnormal";

    /** 停用中的旧规范规则编码，改名未涉及。 */
    private static final Set<String> LEGACY_NAMED_RULES = Set.of(
        "wq_cod_direct_breach", "wq_conductivity_direct_breach");

    /**
     * 规则名必须唯一。
     */
    @Test
    void ruleNamesAreUnique() {
        List<RuleRow> rows = parseRows();

        assertThat(rows).as("应解析出 11 条规则").hasSize(11);
        assertThat(rows.stream().map(RuleRow::name).toList())
            .as("规则名不得重复——重名会让报警列表无法区分触发源")
            .doesNotHaveDuplicates();
    }

    /**
     * 名称前缀必须与规则自身的 {@code warning_level} 一致。
     *
     * <p>这是本次改名最核心的约束：前缀里的级别词一旦与 {@code warning_level} 脱节，
     * 现场按名称排定处置优先级就会排错。</p>
     */
    @Test
    void namePrefixMatchesWarningLevel() {
        parseRows().stream()
            .filter(row -> !LEGACY_NAMED_RULES.contains(row.code()))
            .filter(row -> !CROSS_METRIC_RULE.equals(row.code()))
            .forEach(row -> {
                if (DEVICE_ABNORMAL.equals(row.conditionType())) {
                    assertThat(row.name())
                        .as("规则 %s 表达的是检测设备本身不可信，不是水质超标，应用【重视】而非风险级别",
                            row.code())
                        .startsWith(DEVICE_HEALTH_PREFIX);
                    return;
                }
                String levelWord = LEVEL_WORD.get(row.warningLevel());
                assertThat(levelWord)
                    .as("规则 %s 使用了未预期的告警级别 %s", row.code(), row.warningLevel())
                    .isNotNull();
                assertThat(row.name())
                    .as("规则 %s 的级别是 %s，名称应以【%s风险】开头", row.code(), row.warningLevel(), levelWord)
                    .startsWith("【" + levelWord + "风险】");
            });
    }

    /**
     * 名称必须带指标展示名。
     */
    @Test
    void nameCarriesMetricLabel() {
        parseRows().stream()
            .filter(row -> !LEGACY_NAMED_RULES.contains(row.code()))
            .filter(row -> !CROSS_METRIC_RULE.equals(row.code()))
            .forEach(row -> {
                String metricLabel = METRIC_LABELS.get(row.metricCode());
                assertThat(metricLabel)
                    .as("规则 %s 使用了未预期的指标编码 %s", row.code(), row.metricCode())
                    .isNotNull();
                assertThat(row.name())
                    .as("规则 %s 的名称缺少指标名「%s」", row.code(), metricLabel)
                    .contains(metricLabel);
            });
    }

    /**
     * 每个条件类型要么落在前缀规范内，要么显式登记为豁免。
     *
     * <p>防止后续新增条件类型时，命名规范被悄悄绕过——新类型若既不遵守前缀、
     * 也不在本测试的豁免清单里，本用例直接失败。</p>
     */
    @Test
    void everyConditionTypeIsEitherPrefixedOrExplicitlyExempt() {
        Map<String, String> knownPrefix = Map.of(
            DEVICE_ABNORMAL, DEVICE_HEALTH_PREFIX,
            "SEVERE_EXCEED", "【三级风险】",
            "LEVEL2_BREACH", "【二级风险】",
            "RISING_RISK", "【一级风险】");

        parseRows().forEach(row -> {
            if (PREFIX_EXEMPT_CONDITION_TYPES.contains(row.conditionType())) {
                return;
            }
            assertThat(knownPrefix)
                .as("条件类型 %s（规则 %s）既未登记前缀，也不在豁免清单中——"
                    + "新增条件类型时必须同时决定它的命名前缀", row.conditionType(), row.code())
                .containsKey(row.conditionType());
            assertThat(row.name())
                .as("规则 %s 的名称未以约定前缀「%s」开头",
                    row.code(), knownPrefix.get(row.conditionType()))
                .startsWith(knownPrefix.get(row.conditionType()));
        });
    }

    /**
     * 跨指标的水位较低规则不带单一指标名，也不带风险前缀。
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

        assertThat(name).isEqualTo("水位较低");
        assertThat(name)
            .as("跨指标规则不得带单一指标名")
            .doesNotContain("COD", "电导率");
    }

    /**
     * 停用中的超阈值规则保持旧形态。
     *
     * <p>改名未涉及这两条规则，它们仍是「指标 + 类型」且无级别前缀。
     * 若后续给它们改名，本用例会失败——届时按新规范调整并同步豁免清单。</p>
     */
    @Test
    void legacyNamedRulesKeepOldForm() {
        List<RuleRow> legacy = parseRows().stream()
            .filter(row -> LEGACY_NAMED_RULES.contains(row.code()))
            .toList();

        assertThat(legacy).as("应有 2 条停用中的旧规范规则").hasSize(2);
        legacy.forEach(row -> {
            String metricLabel = METRIC_LABELS.get(row.metricCode());
            assertThat(row.name())
                .as("规则 %s 本次未改名，应保持「指标 + 类型」形态", row.code())
                .startsWith(metricLabel)
                .doesNotContain("【");
        });
    }

    /**
     * 同一指标下的规则名必须互不相同，且规则数与总表一致。
     *
     * <p>COD 有 6 条、电导率有 5 条：水位较低是跨指标规则，但规则行必须落一个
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
            .as("COD 应有 6 条规则：水位较低 + 设备异常/三级/二级/持续上涨/超阈值")
            .hasSize(6);
        assertThat(byMetric.get("CONDUCTIVITY"))
            .as("电导率应有 5 条规则：设备异常/三级/二级/持续上涨/超阈值")
            .hasSize(5);
    }

    /**
     * 改名脚本与种子脚本给出的规则名必须一致。
     *
     * <p>两者是同一份命名规范的两个载体：种子脚本面向新装环境，
     * 改名脚本面向已落库环境。任何一侧漏改，就会出现「新环境名字对、老环境还是旧名」
     * 或反之的偏差，而这种偏差只在运行期看报警列表时才暴露，故在此静态对齐。</p>
     */
    @Test
    void renameScriptAgreesWithSeedScript() {
        Map<String, String> seedNames = new LinkedHashMap<>();
        parseRows().forEach(row -> seedNames.put(row.code(), row.name()));

        Map<String, String> renamed = parseRenameMapping();

        assertThat(renamed).as("改名脚本应覆盖 9 条规则").hasSize(9);
        renamed.forEach((code, name) -> {
            assertThat(seedNames)
                .as("改名脚本里的规则 %s 在种子脚本中不存在", code)
                .containsKey(code);
            assertThat(seedNames.get(code))
                .as("规则 %s 的名称在种子脚本与改名脚本之间不一致", code)
                .isEqualTo(name);
        });
        assertThat(renamed.keySet())
            .as("停用中的超阈值规则本次不改名，不应出现在改名脚本里")
            .doesNotContainAnyElementsOf(LEGACY_NAMED_RULES);
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 逐行解析脚本中的规则 insert。
     *
     * @return 规则行列表
     */
    private static List<RuleRow> parseRows() {
        String sql = read(RULES_SCRIPT).lines()
            .filter(line -> !line.stripLeading().startsWith("--"))
            .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
            .toString();
        List<RuleRow> rows = new ArrayList<>();
        Matcher matcher = RULE_NAME_ROW.matcher(sql);
        while (matcher.find()) {
            rows.add(new RuleRow(matcher.group(1), matcher.group(2), matcher.group(3),
                matcher.group(4), matcher.group(5)));
        }
        return rows;
    }

    /**
     * 解析改名脚本的规则编码 → 新名称映射。
     *
     * @return 映射表
     */
    private static Map<String, String> parseRenameMapping() {
        Matcher matcher = RENAME_ROW.matcher(read(RENAME_SCRIPT));
        Map<String, String> mapping = new LinkedHashMap<>();
        while (matcher.find()) {
            mapping.put(matcher.group(1), matcher.group(2));
        }
        return mapping;
    }

    /**
     * 规则行。
     *
     * @param code 规则编码
     * @param name 规则名
     * @param metricCode 指标编码
     * @param conditionType 条件类型
     * @param warningLevel 告警级别
     */
    private record RuleRow(String code, String name, String metricCode,
                           String conditionType, String warningLevel) {
    }

    /**
     * 读取规则种子脚本。
     *
     * @return 脚本内容
     */
    private static String read(String relativePath) {
        Path script = repositoryRoot().resolve(relativePath);
        assertThat(Files.isRegularFile(script)).as("脚本必须存在：%s", relativePath).isTrue();
        try {
            return Files.readString(script);
        } catch (Exception e) {
            throw new IllegalStateException("读取脚本失败: " + relativePath, e);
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
