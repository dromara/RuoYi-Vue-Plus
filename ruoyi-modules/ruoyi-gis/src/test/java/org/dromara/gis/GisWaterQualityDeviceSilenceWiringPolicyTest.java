package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 设备异常静默窗口「接线」的策略测试。
 *
 * <p>静默窗口的实现分成两半：判定逻辑在纯函数里（由
 * {@code GisWaterQualityDeviceSilenceSupportTest} 穷举），而<b>有没有被用上</b>取决于
 * 编排层有没有把推导结果一路传到门控。这一半没有任何行为测试守得住——
 * 把 {@code evaluateMetric} 里的推导调用删掉，全部单测依然全绿，只是功能悄悄变成了空转。</p>
 *
 * <p>这正是仓库里「只在运行期暴露的契约一律做成静态交叉校验」那一条的适用场景，
 * 因此这里对源码做契约断言。⚠️ 断言前<b>必须剥掉注释</b>：把调用语句注释掉（正是要拦的场景）
 * 在朴素 {@code contains} 下依然会命中。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityDeviceSilenceWiringPolicyTest {

    /** 水质报警评估实现相对仓库根的路径。 */
    private static final String IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningServiceImpl.java";

    /** 门控纯函数相对仓库根的路径。 */
    private static final String GATE =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisWaterQualityGateSupport.java";

    /** 参数服务实现相对仓库根的路径。 */
    private static final String PARAM_IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningParamServiceImpl.java";

    /**
     * 静默时刻集合由指标维度推导，并且用上了阈值里的日常上界与异常上界。
     */
    @Test
    void metricEvaluationDerivesSilenceFromBothThresholdBounds() {
        String evaluateMetric = method(read(IMPL), "private void evaluateMetric(");

        assertThat(evaluateMetric)
            .as("必须推导静默时刻集合，否则整条静默链路是空转")
            .contains("GisWaterQualityDeviceSilenceSupport.silencedTimes(");
        assertThat(evaluateMetric)
            .as("提前解除的判据依赖日常上界 U_normal")
            .contains("getUpperNormal()");
        assertThat(evaluateMetric)
            .as("设备异常判据依赖异常上界 U_abnormal，两者必须取自同一个阈值对象")
            .contains("getUpperAbnormal()");
        assertThat(evaluateMetric)
            .as("推导结果必须传进逐点推进")
            .contains("silencedTimes, params);");
    }

    /**
     * 逐点推进把静默标志求值出来，并传给条件求值。
     */
    @Test
    void pointAdvanceResolvesAndForwardsSilence() {
        String advancePoint = method(read(IMPL), "private void advancePoint(");

        assertThat(advancePoint)
            .as("静默是时刻维度的属性，必须按本点采样时刻查集合")
            .contains("silencedTimes.contains(");
        assertThat(advancePoint)
            .as("静默标志必须落位到局部变量 silenced")
            .contains("boolean silenced = ");
        assertThat(advancePoint)
            .as("必须把 silenced 传进 resolveGround")
            .contains("silenced, threshold");
    }

    /**
     * 条件求值把静默标志喂给门控。
     */
    @Test
    void conditionResolutionFeedsSilenceIntoTheGate() {
        String resolveGround = method(read(IMPL), "private RuleGround resolveGround(");

        assertThat(resolveGround)
            .as("必须调用四道门的统一入口")
            .contains("GisWaterQualityGateSupport.blocked(");
        assertThat(resolveGround)
            .as("静默标志必须作为参数传进门控，而不是被忽略")
            .contains("deviceAbnormal, silenced, t2");
    }

    /**
     * 第四道门确实参与了门控判定，且豁免清单只放水位异常与设备异常自身。
     */
    @Test
    void gateWiresTheDeviceSilenceDoorWithTheAgreedExemptions() {
        String gate = read(GATE);

        assertThat(gate).contains("public static boolean blockedByDeviceSilence(");
        assertThat(method(gate, "public static boolean blocked("))
            .as("第四道门必须真的参与 blocked 的判定")
            .contains("blockedByDeviceSilence(conditionType, silenced)");

        String exemptions = gate.substring(
            gate.indexOf("DEVICE_SILENCE_EXEMPT_CONDITION_TYPES = Set.of("));
        exemptions = exemptions.substring(0, exemptions.indexOf(");"));
        assertThat(exemptions)
            .as("水位异常是跨指标的第一道门，不能被静默挡住")
            .contains("WATER_LEVEL_ABNORMAL");
        assertThat(exemptions)
            .as("挡住设备异常自身会让它永远无法自动恢复")
            .contains("DEVICE_VALUE_ABNORMAL");
        assertThat(exemptions)
            .as("持续上涨风险在静默期内必须被挡住，这是本门相对点位级门的唯一增量")
            .doesNotContain("RISING_RISK");
    }

    /**
     * 静默窗口不得超过评估上下文窗口。
     *
     * <p>静默状态的推导要在候选点之前的上下文里重走一遍；窗口比上下文还长时，
     * 开启窗口的那个设备异常点落在加载范围之外，静默状态会丢失。构建期由
     * {@code GisWaterQualityWarningParamPolicyTest} 守住默认值，运行期由写入校验守住改值。</p>
     */
    @Test
    void writeValidationRejectsSilenceWindowLongerThanEvaluationContext() {
        String validateCrossField = method(read(PARAM_IMPL), "private void validateCrossField(");

        assertThat(validateCrossField)
            .as("改值必须做跨字段校验，否则运维把窗口调大就会静默失效")
            .contains("KEY_DEVICE_ABNORMAL_SILENCE_MINUTES")
            .contains("EVALUATION_CONTEXT_MINUTES");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 截取方法体。
     *
     * @param source 源码
     * @param signature 方法签名前缀
     * @return 方法体文本；未找到时返回空串以使断言失败
     */
    private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        if (start < 0) {
            return "";
        }
        int end = source.indexOf("\n    }", start);
        return end < 0 ? source.substring(start) : source.substring(start, end);
    }

    /**
     * 读取仓库内文件并剥掉注释。
     *
     * <p>剥注释是必须的：把调用语句注释掉正是本测试要拦的场景，而注释文本照样能被
     * {@code contains} 命中（该陷阱实测踩过多次）。</p>
     *
     * @param relative 相对仓库根路径
     * @return 去掉注释后的源码
     */
    private static String read(String relative) {
        Path file = repositoryRoot().resolve(relative);
        assertThat(Files.isRegularFile(file)).as("文件必须存在：%s", relative).isTrue();
        try {
            return Files.readString(file)
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "");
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
