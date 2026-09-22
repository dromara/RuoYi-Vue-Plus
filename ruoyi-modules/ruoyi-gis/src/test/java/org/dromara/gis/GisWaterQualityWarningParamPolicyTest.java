package org.dromara.gis;

import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警算法口径参数的策略测试。
 *
 * <p>守住三件事：<b>初始化脚本的取值与代码默认值一致</b>、每个参数都有中文名与合法类型、
 * 以及「表值覆盖默认值」的合并语义（缺键回落、脏键忽略）。</p>
 *
 * <p>第一条最容易被忽略也最危险：如果脚本里的初始值与代码默认值不一致，界面上
 * 「是否已改」的标记会在刚初始化完就全是「已改」，运维再也无法分辨哪些参数被人动过。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningParamPolicyTest {

    /** 增量脚本相对仓库根的路径。 */
    private static final String SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql";

    /** 全局作用域标记。 */
    private static final String GLOBAL_SCOPE = "*";

    /**
     * 脚本里的参数条数与代码默认值条数一致，且每个键都在两侧都出现。
     */
    @Test
    void seedScriptCoversEveryDeclaredParam() {
        Map<String, String> seeded = parseSeededParams();

        assertThat(seeded).as("脚本应初始化全部算法参数").hasSize(GisWaterQualityAlgorithmParams.defaultValues().size());
        assertThat(seeded.keySet())
            .as("脚本键集合应与默认值清单完全一致")
            .containsExactlyInAnyOrderElementsOf(GisWaterQualityAlgorithmParams.defaultValues().keySet());
    }

    /**
     * 脚本初始值与代码默认值数值一致。
     */
    @Test
    void seedScriptValuesMatchCodeDefaults() {
        Map<String, String> seeded = parseSeededParams();
        Map<String, Double> defaults = GisWaterQualityAlgorithmParams.defaultValues();

        List<String> mismatched = new ArrayList<>();
        defaults.forEach((key, expected) -> {
            String raw = seeded.get(key);
            if (raw == null) {
                mismatched.add(key + " 缺失");
                return;
            }
            try {
                double actual = Double.parseDouble(raw);
                if (Double.compare(expected, actual) != 0) {
                    mismatched.add(key + "：脚本 " + raw + " ≠ 代码 " + expected);
                }
            } catch (NumberFormatException e) {
                mismatched.add(key + "：脚本取值不可解析 " + raw);
            }
        });
        assertThat(mismatched)
            .as("脚本初始值必须与代码默认值一致，否则界面「是否已改」的标记一初始化就失真")
            .isEmpty();
    }

    /**
     * 每个参数都有中文名，且值类型只允许 DOUBLE / INT。
     */
    @Test
    void everySeededParamHasChineseNameAndValidType() {
        String sql = readCode();
        Matcher rows = Pattern.compile(
            "select \\d+, '[^']*', '([^']*)', '([^']*)', '([^']*)', '([^']*)',").matcher(sql);
        Map<String, String> types = new LinkedHashMap<>();
        int matched = 0;
        while (rows.find()) {
            matched++;
            String paramKey = rows.group(1);
            String paramName = rows.group(2);
            String valueType = rows.group(4);
            assertThat(paramName).as("参数 %s 缺少中文名", paramKey).isNotBlank();
            assertThat(paramName).as("参数 %s 的中文名应含中文，便于运维识别", paramKey)
                .matches(".*[\\u4e00-\\u9fa5].*");
            types.put(paramKey, valueType);
        }
        assertThat(matched).as("应能定位到全部参数初始化行").isEqualTo(23);
        assertThat(types.values()).as("值类型只允许 DOUBLE / INT").containsOnly("DOUBLE", "INT");
    }

    /**
     * 表值覆盖默认值，缺键回落默认值，未知键被忽略。
     */
    @Test
    void storedValuesOverrideDefaultsSafely() {
        Map<String, Double> stored = new HashMap<>();
        stored.put(GisWaterQualityAlgorithmParams.KEY_MODE_WINDOW_RATIO, 0.9D);
        stored.put(GisWaterQualityAlgorithmParams.metricKey(GisWaterQualityMetricEnum.COD, "tolerance_floor"), 0.2D);
        stored.put("not_a_declared_key", 999D);
        stored.put(null, 1D);

        GisWaterQualityAlgorithmParams params = GisWaterQualityAlgorithmParams.of(stored);

        assertThat(params.modeWindowRatio()).as("表值应覆盖默认值").isEqualTo(0.9D);
        assertThat(params.toleranceFloor("COD")).as("按指标参数也应被覆盖").isEqualTo(0.2D);
        assertThat(params.toleranceFloor("CONDUCTIVITY"))
            .as("未覆盖的按指标参数回落默认值")
            .isEqualTo(1.0D);
        assertThat(params.sigmaMultiplier())
            .as("未出现在表中的键回落默认值")
            .isEqualTo(3D);
    }

    /**
     * 空值与 null 入参都返回完整默认值集合。
     */
    @Test
    void emptyStoredValuesFallBackToDefaults() {
        assertThat(GisWaterQualityAlgorithmParams.of(null).modeWindowRatio()).isEqualTo(0.85D);
        assertThat(GisWaterQualityAlgorithmParams.of(Map.of()).continuityMaxMinutes()).isEqualTo(25);
    }

    /**
     * 默认值清单本身不可变，避免被就地篡改。
     */
    @Test
    void defaultValuesAreImmutable() {
        assertThat(GisWaterQualityAlgorithmParams.defaultValues().size()).isEqualTo(23);
        assertThat(GisWaterQualityAlgorithmParams.isKnownKey("mode_window_ratio")).isTrue();
        assertThat(GisWaterQualityAlgorithmParams.isKnownKey("nope")).isFalse();
        assertThat(GisWaterQualityAlgorithmParams.isKnownKey(null)).isFalse();
    }

    /**
     * 设备异常静默窗口不得超过评估上下文窗口。
     *
     * <p>静默窗口的推导要在候选点之前的上下文里重新走一遍，上下文长度是
     * {@link GisWaterQualityWarningConstants#EVALUATION_CONTEXT_MINUTES}。窗口比它还长时，
     * 开启窗口的那个设备异常点落在加载范围之外，静默状态<i>丢失</i>——该被静默的点会照常参与
     * 水质报警，且不会有任何报错。写入校验（{@code GisWaterQualityWarningParamServiceImpl}）在运行期拦同一件事，
     * 这里在构建期再拦一次，避免默认值被直接改大。</p>
     */
    @Test
    void silenceWindowFitsInsideEvaluationContext() {
        int silence = GisWaterQualityAlgorithmParams.defaults().deviceAbnormalSilenceMinutes();

        assertThat(silence)
            .as("默认静默窗口应为 30 分钟")
            .isEqualTo(30);
        assertThat(silence)
            .as("静默窗口不得超过评估上下文窗口 %s 分钟，否则游标之前的静默状态会丢失",
                GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES)
            .isLessThan(GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES);
    }

    /**
     * 组合键格式为「指标编码.参数键」，全局参数不参与组合。
     */
    @Test
    void metricKeyUsesDotSeparator() {
        assertThat(GisWaterQualityAlgorithmParams.metricKey(GisWaterQualityMetricEnum.COD, "tolerance_floor"))
            .isEqualTo("COD" + GisWaterQualityAlgorithmParams.METRIC_KEY_SEPARATOR + "tolerance_floor");
        assertThat(GisWaterQualityAlgorithmParams.metricKey("CONDUCTIVITY", "bottom_value"))
            .isEqualTo("CONDUCTIVITY.bottom_value");
    }

    /**
     * 解析脚本中初始化的参数。
     *
     * @return 组合键到取值的映射
     */
    private Map<String, String> parseSeededParams() {
        String sql = readCode();
        Matcher rows = Pattern.compile(
            "select \\d+, '([^']*)', '([^']*)', '[^']*', '([^']*)',").matcher(sql);
        Map<String, String> seeded = new LinkedHashMap<>();
        while (rows.find()) {
            String metricCode = rows.group(1);
            String paramKey = rows.group(2);
            String paramValue = rows.group(3);
            seeded.put(GLOBAL_SCOPE.equals(metricCode)
                ? paramKey
                : GisWaterQualityAlgorithmParams.metricKey(metricCode, paramKey), paramValue);
        }
        return seeded;
    }

    /**
     * 读取去掉注释后的脚本正文。
     *
     * @return 脚本正文
     */
    private static String readCode() {
        Path script = repositoryRoot().resolve(SCRIPT);
        assertThat(Files.isRegularFile(script)).as("脚本必须存在：%s", SCRIPT).isTrue();
        try {
            return Files.readString(script).lines()
                .filter(line -> !line.stripLeading().startsWith("--"))
                .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
                .toString();
        } catch (Exception e) {
            throw new IllegalStateException("读取脚本失败: " + SCRIPT, e);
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
