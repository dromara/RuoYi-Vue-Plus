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
 * 水质报警规则种子脚本的策略测试。
 *
 * <p>守住四件事，每一件都对应一类「脚本跑成功但系统不对」的故障：</p>
 *
 * <ol>
 *   <li><b>规则条数与点数口径</b>：11 条规则、{@code confirm_points} / {@code recover_points}
 *       与《水质报警规则》§4 总表逐行一致。差一个点不会报错，只会让报警晚一轮或早一轮。</li>
 *   <li><b>停用既有规则的一次性语义</b>：既有的两条 {@code CONTINUOUS_RISING} 必须被停用，
 *       且重跑不能覆盖运维后续手工恢复的启停状态。</li>
 *   <li><b>菜单与权限点自洽</b>：脚本里的 {@code perms} 必须在控制器上有对应的
 *       {@code @SaCheckPermission}，{@code component} 路径必须指向前端真实存在的文件。
 *       两者任一写错的表现分别是「按钮点了 403」与「菜单点开是白页」。</li>
 *   <li><b>非破坏性与无凭据</b>：不得出现 delete / drop，不得出现密码或密钥。</li>
 * </ol>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningSeedSqlPolicyTest {

    /** 规则种子脚本相对仓库根的路径。 */
    private static final String RULES_SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql";

    /** 建表与字典脚本相对仓库根的路径。 */
    private static final String ENGINE_SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql";

    /**
     * 解析规则 insert 的 select 列表。
     *
     * <p>分组依次为：规则编码、规则名、指标编码、条件类型、固定阈值、倍数阈值、确认点数、恢复点数、等级、类型。</p>
     */
    private static final Pattern RULE_ROW = Pattern.compile(
        "select\\s+\\d+,\\s*'([a-z0-9_]+)',\\s*'([^']*)',\\s*'METRIC_DATA',\\s*'([A-Z_]+)',\\s*'([A-Z0-9_]+)',\\s*"
            + "(null|[\\d.]+),\\s*(null|[\\d.]+),\\s*(\\d+),\\s*(\\d+),\\s*'([A-Z0-9_]+)',\\s*'([A-Z_]+)'");

    /** §4 总表的期望值：编码 → (条件类型, 指标, 等级, 确认点数, 恢复点数, 固定阈值, 倍数阈值)。 */
    private static final Map<String, ExpectedRule> EXPECTED = expectedRules();

    /**
     * 11 条规则必须全部落库，且字段口径与 §4 总表逐行一致。
     */
    @Test
    void seedsElevenRulesMatchingTheSpecificationTable() {
        Map<String, ExpectedRule> actual = parseRules();

        assertThat(actual.keySet())
            .as("规则编码集合应与 §4 总表一一对应")
            .containsExactlyInAnyOrderElementsOf(EXPECTED.keySet());
        assertThat(actual).hasSize(11);
        EXPECTED.forEach((code, expected) -> assertThat(actual.get(code))
            .as("规则 %s 的字段口径应与总表一致", code)
            .isEqualTo(expected));
    }

    /**
     * 每条规则都必须按 {@code rule_code} 判重，重跑不得重复插入，也不允许删了重插。
     */
    @Test
    void everyRuleInsertIsIdempotentAndNonDestructive() {
        String sql = readCode(RULES_SCRIPT);

        int ruleInserts = count(sql, "(?i)insert into gis_warning_rule");
        assertThat(ruleInserts).as("应插入 11 条规则").isEqualTo(11);
        assertThat(count(sql, "(?i)not exists"))
            .as("每条 insert（含字典、菜单、授权）都要带 not exists 判重")
            .isEqualTo(count(sql, "(?i)insert into "));
        assertThat(sql)
            .as("不得删除业务数据")
            .doesNotContainIgnoringCase("delete from")
            .doesNotContainIgnoringCase("drop table")
            .doesNotContainIgnoringCase("truncate ");
    }

    /**
     * 既有的两条「连续上升」规则必须被停用，且带一次性标记。
     *
     * <p>该表的 {@code enabled} / {@code status} 是反向语义（{@code 0} = 启用），
     * 因此停用是置 {@code '1'}，写反的后果是「旧规则照常启用、与新引擎重复出报」。</p>
     */
    @Test
    void disablesLegacyContinuousRisingRulesOnceOnly() {
        String sql = readCode(RULES_SCRIPT);

        assertThat(sql)
            .as("必须停用既有的两条连续上升规则")
            .contains("'cod_continuous_rising', 'conductivity_continuous_rising'");
        assertThat(sql)
            .as("反向语义：停用是 enabled = '1'")
            .contains("enabled     = '1'")
            .contains("status      = '1'");
        assertThat(sql)
            .as("必须只在当前仍启用时执行，否则重跑会覆盖运维手工恢复的启停状态")
            .contains("and enabled = '0'");
        assertThat(sql)
            .as("一次性标记：remark 已有接管说明时不再重复停用")
            .contains("remark not like '%已由水质预警引擎接管%'");
        assertThat(count(sql, "(?i)update gis_warning_rule"))
            .as("停用动作只应有一处")
            .isEqualTo(1);
    }

    /**
     * 阈值派生状态字典必须有类型定义与全部三个取值。
     *
     * <p>缺取值的表现是「列表页出现空白标签」，缺类型定义则整列都渲染不出中文。</p>
     */
    @Test
    void thresholdStatusDictionaryIsComplete() {
        String sql = readCode(RULES_SCRIPT);

        assertThat(sql)
            .contains("'gis_water_quality_threshold_status'")
            .contains("insert into sys_dict_type");
        for (String value : List.of("OK", "INSUFFICIENT", "OUT_OF_RANGE")) {
            assertThat(sql)
                .as("字典缺少取值 %s", value)
                .contains("'" + value + "', 'gis_water_quality_threshold_status'");
        }
    }

    /**
     * 菜单里的每个权限点都必须在控制器上有对应的 {@code @SaCheckPermission}。
     *
     * <p>两者写不一致的表现是「菜单可见、按钮点了返回 403」，而权限点写多的表现是
     * 「控制器永远拒绝，接口形同虚设」。以脚本为准反向校验控制器，两个方向都能拦住。</p>
     */
    @Test
    void everyMenuPermissionIsDeclaredOnSomeController() {
        String sql = readCode(RULES_SCRIPT);
        String controllers = read("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/"
            + "GisWaterQualityThresholdController.java")
            + read("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/"
            + "GisWaterQualityWarningParamController.java");

        // 从「判重条件」里取权限点：每条菜单恰好一处，避免与 insert 的 select 列表重复计数
        List<String> perms = new ArrayList<>();
        Matcher matcher = Pattern.compile("perms = '((?:gis):[A-Za-z]+:[A-Za-z]+)'").matcher(sql);
        while (matcher.find()) {
            perms.add(matcher.group(1));
        }
        assertThat(perms)
            .as("脚本应登记 5 个权限点")
            .hasSize(5)
            .doesNotHaveDuplicates();
        for (String perm : perms) {
            assertThat(controllers)
                .as("控制器未声明权限点 %s", perm)
                .contains("\"" + perm + "\"");
        }
    }

    /**
     * 菜单的 {@code component} 路径必须指向前端真实存在的页面文件。
     *
     * <p>路径写错的表现是「菜单能点开但内容是空白页」，且不带任何报错。</p>
     */
    @Test
    void everyMenuComponentPointsToAnExistingView() {
        String sql = readCode(RULES_SCRIPT);

        List<String> components = new ArrayList<>();
        Matcher matcher = Pattern.compile("'(gisControl/[a-z-]+/index)'").matcher(sql);
        while (matcher.find()) {
            components.add(matcher.group(1));
        }
        assertThat(components)
            .as("应登记 2 个页面菜单")
            .hasSize(2)
            .doesNotHaveDuplicates();
        for (String component : components) {
            Path view = repositoryRoot().resolve("nanda-gis-web/src/views/" + component + ".vue");
            assertThat(Files.isRegularFile(view))
                .as("菜单 component 指向的页面不存在：%s", component)
                .isTrue();
        }
    }

    /**
     * 页面菜单只授权给已拥有父菜单的角色，避免硬编码角色清单。
     */
    @Test
    void menuGrantsAreDerivedFromTheParentMenu() {
        String sql = readCode(RULES_SCRIPT);

        assertThat(sql)
            .contains("insert into sys_role_menu")
            .as("授权必须从「已有父菜单」的角色推导，而不是写死角色ID")
            .contains("where rm.menu_id = @warning_group_menu");
        assertThat(count(sql, "(?i)insert into sys_role_menu")).isEqualTo(1);
    }

    /**
     * 脚本不得包含凭据或密钥。
     */
    @Test
    void scriptCarriesNoCredentials() {
        String sql = read(RULES_SCRIPT);

        assertThat(sql)
            .doesNotContainIgnoringCase("password")
            .doesNotContainIgnoringCase("secret")
            .doesNotContain("muniu@2022");
    }

    /**
     * 两份脚本的上线顺序必须写在注释里。
     *
     * <p>引擎脚本是纯附加性的、可以先跑；规则脚本会停用既有规则，属行为变更，
     * 必须与引擎代码一同上线。顺序写错的窗口期表现是「该指标完全没有报警」。</p>
     */
    @Test
    void bothScriptsDocumentTheirRolloutOrder() {
        assertThat(read(RULES_SCRIPT))
            .as("规则脚本必须说明自己是行为变更、不能先于引擎执行")
            .contains("2026-09-15-gis-water-quality-warning-engine.sql")
            .contains("行为变更");
        assertThat(read(ENGINE_SCRIPT))
            .as("引擎脚本必须说明自己是附加性的、规则脚本负责行为变更")
            .contains("2026-09-15-gis-water-quality-warning-rules.sql");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 解析脚本里全部规则 insert 的字段元组。
     *
     * @return 规则编码 → 字段元组
     */
    private static Map<String, ExpectedRule> parseRules() {
        String sql = readCode(RULES_SCRIPT);
        Map<String, ExpectedRule> rules = new LinkedHashMap<>();
        Matcher matcher = RULE_ROW.matcher(sql);
        while (matcher.find()) {
            rules.put(matcher.group(1), new ExpectedRule(
                matcher.group(4),
                matcher.group(3),
                Integer.parseInt(matcher.group(7)),
                Integer.parseInt(matcher.group(8)),
                optionalValue(matcher.group(5)),
                optionalValue(matcher.group(6)),
                matcher.group(2)));
        }
        return rules;
    }

    /**
     * 把 SQL 里的 {@code null} 字面量转成真正的 null。
     *
     * @param raw 原始文本
     * @return 数值；{@code null} 字面量返回null
     */
    private static Double optionalValue(String raw) {
        return "null".equalsIgnoreCase(raw) ? null : Double.valueOf(raw);
    }

    /**
     * 构造 §4 总表的期望值。
     *
     * @return 规则编码 → 期望字段元组
     */
    private static Map<String, ExpectedRule> expectedRules() {
        Map<String, ExpectedRule> expected = new LinkedHashMap<>();
        // 水位异常：跨指标判定，规则行的 metric_code 取 COD（该判定的左值指标）
        expected.put("wq_water_level_abnormal",
            new ExpectedRule("WATER_LEVEL_ABNORMAL", "COD", 1, 1, null, null, "水位较低"));
        expected.put("wq_cod_device_abnormal",
            new ExpectedRule("DEVICE_VALUE_ABNORMAL", "COD", 1, 1, null, null, "【重视】COD设备健康情况"));
        expected.put("wq_conductivity_device_abnormal",
            new ExpectedRule("DEVICE_VALUE_ABNORMAL", "CONDUCTIVITY", 1, 1, null, null, "【重视】电导率设备健康情况"));
        // 三级：COD 用固定阈值 40，电导率用 1.3 × T2
        expected.put("wq_cod_severe_exceed",
            new ExpectedRule("SEVERE_EXCEED", "COD", 1, 1, 40D, null, "【三级风险】COD超标"));
        expected.put("wq_conductivity_severe_exceed",
            new ExpectedRule("SEVERE_EXCEED", "CONDUCTIVITY", 1, 1, null, 1.3D, "【三级风险】电导率超标"));
        // 二级破阈：4 点确认、4 点恢复
        expected.put("wq_cod_level2_breach",
            new ExpectedRule("LEVEL2_BREACH", "COD", 4, 4, null, null, "【二级风险】COD破阈"));
        expected.put("wq_conductivity_level2_breach",
            new ExpectedRule("LEVEL2_BREACH", "CONDUCTIVITY", 4, 4, null, null, "【二级风险】电导率破阈"));
        // 持续上涨风险：总表写「5 个点」确认、2 点恢复
        expected.put("wq_cod_rising_risk",
            new ExpectedRule("RISING_RISK", "COD", 5, 2, null, null, "【一级风险】COD持续上涨"));
        expected.put("wq_conductivity_rising_risk",
            new ExpectedRule("RISING_RISK", "CONDUCTIVITY", 5, 2, null, null, "【一级风险】电导率持续上涨"));
        // 超阈值报警：3 点确认、4 点恢复
        expected.put("wq_cod_direct_breach",
            new ExpectedRule("DIRECT_BREACH", "COD", 3, 4, null, null, "COD超阈值报警"));
        expected.put("wq_conductivity_direct_breach",
            new ExpectedRule("DIRECT_BREACH", "CONDUCTIVITY", 3, 4, null, null, "电导率超阈值报警"));
        return Map.copyOf(expected);
    }

    /**
     * 规则字段元组。
     *
     * <p>用 record 的自动 {@code equals} 与 {@code toString}：断言失败时 AssertJ 会把
     * 两侧的全部字段打印出来，字段名由 {@code toString} 的 {@code 组件=值} 形式给出，够定位。</p>
     *
     * @param conditionType 条件类型
     * @param metricCode 指标编码
     * @param confirmPoints 确认点数
     * @param recoverPoints 恢复点数
     * @param thresholdValue 固定阈值
     * @param thresholdMultiplier 倍数阈值
     * @param ruleName 规则名
     */
    private record ExpectedRule(String conditionType, String metricCode, int confirmPoints, int recoverPoints,
                                Double thresholdValue, Double thresholdMultiplier, String ruleName) {
    }

    /**
     * 读取仓库内文件内容。
     *
     * @param relative 相对仓库根的路径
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
     * 读取去掉 `--` 注释行后的脚本正文。
     *
     * @param relative 相对仓库根的路径
     * @return 去掉注释的正文
     */
    private static String readCode(String relative) {
        return read(relative).lines()
            .filter(line -> !line.stripLeading().startsWith("--"))
            .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
            .toString();
    }

    /**
     * 统计匹配次数。
     *
     * @param text 原文本
     * @param regex 正则
     * @return 次数
     */
    private static int count(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        int n = 0;
        while (matcher.find()) {
            n++;
        }
        return n;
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
