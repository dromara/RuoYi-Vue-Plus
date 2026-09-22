package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 「重置周期」接线的策略测试。
 *
 * <p>本能力的判定逻辑在纯函数里（由 {@code GisWarningResetPeriodSupportTest} 穷举），
 * 而<b>有没有被用上</b>取决于编排层有没有把判定结果一路传到清零动作、以及每轮有没有跑全局清扫。
 * 这一半没有任何行为测试守得住：把 {@code advancePoint} 里的清零调用删掉，全部单测依然全绿，
 * 只是功能悄悄变成了空转。</p>
 *
 * <p>这正是仓库里「只在运行期暴露的契约一律做成静态交叉校验」的适用场景。
 * ⚠️ 断言前<b>必须剥掉注释</b>：把调用语句注释掉（正是要拦的场景）在朴素 {@code contains} 下依然命中。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningResetIntervalWiringPolicyTest {

    /** 水质报警评估实现相对仓库根的路径。 */
    private static final String IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningServiceImpl.java";

    /**
     * 每轮评估必须执行一次全局清扫（关上一周期未闭环的报警）。
     */
    @Test
    void evaluateOnceExpiresPreviousPeriodWarnings() {
        String evaluateOnce = stripComments(method(read(IMPL), "public int evaluateOnce("));

        assertThat(evaluateOnce)
            .as("每轮评估必须先清扫上一周期的未闭环报警，否则到期报警永远不会被关闭")
            .contains("expireWarningsOfPreviousPeriod(");
    }

    /**
     * 清扫必须按「距当前时刻最近的已到来边界」取截止点。
     */
    @Test
    void expireUsesPeriodCutoffRatherThanNow() {
        String expire = stripComments(method(read(IMPL), "private void expireWarningsOfPreviousPeriod("));

        assertThat(expire)
            .as("截止点必须由周期边界算出，而不是用当前时刻——用 now 会把本周期刚产生的报警一并关掉")
            .contains("cutoffBeforeReset(");
        assertThat(expire)
            .as("周期取自参数表，配置改动即时生效")
            .contains("resetIntervalHours()");
        assertThat(expire)
            .as("必须调用 Mapper 的按时间关闭方法")
            .contains("expireOpenWarningsBefore(");
    }

    /**
     * 逐点推进必须**在推进状态机之前**判跨界并清零。
     *
     * <p>顺序是本条的重点：先清零再推进，本点才作为新周期的第一个点被正常判定；
     * 若反过来，本点会带着上一周期的计数参与判定（等价于重置晚了一个点）。</p>
     */
    @Test
    void advancePointResetsBeforeStateMachine() {
        String advance = stripComments(method(read(IMPL), "private void advancePoint("));

        int resetCall = advance.indexOf("resetForNewPeriod(");
        int advanceCall = advance.indexOf("GisWaterQualityRuleStateMachine\n");
        assertThat(resetCall)
            .as("必须调用跨周期清零")
            .isGreaterThanOrEqualTo(0);
        assertThat(advanceCall)
            .as("必须仍在推进状态机")
            .isGreaterThanOrEqualTo(0);
        assertThat(resetCall)
            .as("清零必须发生在状态机推进之前，否则本点会带着上一周期的计数参与判定")
            .isLessThan(advanceCall);
    }

    /**
     * 跨界判定必须用采样时刻，且跨界即断段。
     */
    @Test
    void crossingForcesSegmentBreak() {
        String advance = stripComments(method(read(IMPL), "private void advancePoint("));

        assertThat(advance)
            .as("必须调用周期跨界判定")
            .contains("isResetCrossed(");
        assertThat(advance)
            .as("跨界后必须把 sameSegment 置为 false——只清零不断段会让趋势判据仍借用上一周期的点")
            .containsPattern(Pattern.compile("if\\s*\\(resetPeriod\\)\\s*\\{\\s*sameSegment\\s*=\\s*false;"));
    }

    /**
     * 跨周期时清空未闭环指针。
     *
     * <p>指针不清，后续评估可能再次落到那条已被清扫关闭的记录上。</p>
     */
    @Test
    void resetClearsOpenWarningPointerAndAllCounters() {
        String reset = stripComments(method(read(IMPL), "private void resetForNewPeriod("));

        assertThat(reset).contains("setConfirmCount(0)");
        assertThat(reset).contains("setRecoverCount(0)");
        assertThat(reset).contains("setRiseCount(0)");
        assertThat(reset).contains("setOpenWarningId(null)");
        assertThat(reset)
            .as("阶段必须回到 NORMAL")
            .contains("GisWaterQualityRulePhaseEnum.NORMAL.getCode()");
    }

    /**
     * 终态不可变：写入侧必须有状态校验兜底。
     *
     * <p>不能只依赖「上游一定清空了指针」这个前提——任何一条清空路径被漏掉，
     * 已过期的记录就会被改回 {@code AUTO_RECOVERED} 或被刷新计数，且运行期不报错。</p>
     */
    @Test
    void terminalStatusIsProtectedOnWriteSide() {
        String close = stripComments(method(read(IMPL), "private void closeWarning("));
        String refresh = stripComments(method(read(IMPL), "private void refreshOpenWarning("));

        assertThat(close)
            .as("自动恢复写库前必须校验记录仍属未闭环，否则会把已过期记录改回 AUTO_RECOVERED")
            .contains("isOpenWarning(");
        assertThat(refresh)
            .as("滚动刷新前必须校验记录仍属未闭环，否则会刷新已过期记录的计数")
            .contains("isOpenStatus(");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 截取某方法的源码片段。
     *
     * @param source 源码
     * @param signature 方法签名前缀
     * @return 方法片段；未找到时返回空串使断言失败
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
     * 剥掉行注释与块注释。
     *
     * @param source 源码
     * @return 去注释后的源码
     */
    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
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
