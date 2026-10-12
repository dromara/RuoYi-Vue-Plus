package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 报警提示窗接线的策略测试。
 *
 * <p>提示窗的判定在纯函数里（由 {@code GisWarningPopupStateMachineTest} 穷举），
 * 但<b>有没有被编排层调用</b>没有任何行为测试守得住：把引擎里对提示窗服务的那一行删掉，
 * 状态机单测依然全绿，只是功能悄悄变成了空转。这里对编排层做静态断言。</p>
 *
 * <p>⚠️ 断言前必须剥掉注释：把调用语句注释掉（正是要拦的场景）在朴素 {@code contains} 下依然命中。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningPopupWiringPolicyTest {

    /** 水质报警评估实现相对仓库根的路径。 */
    private static final String IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningServiceImpl.java";

    /**
     * 一/二/三级风险报警产出后必须驱动提示窗。
     */
    @Test
    void createWarningDrivesPopupForRiskAlarms() {
        String createWarning = stripComments(method(read(IMPL), "private GisWarningRecord createWarning("));

        assertThat(createWarning)
            .as("一/二/三级风险报警必须驱动提示窗聚合")
            .contains("warningPopupService.onRiskAlarm(");
        assertThat(createWarning)
            .as("只有入窗报警才驱动提示窗，水位/设备健康仍走逐条通知")
            .contains("GisWarningPopupStateMachine.isPopupAlarm(");
    }

    /**
     * 跨重置边界必须刷新活动提示窗。
     */
    @Test
    void resetBoundaryExpiresPopup() {
        String expire = stripComments(method(read(IMPL), "private void expireWarningsOfPreviousPeriod("));

        assertThat(expire)
            .as("跨重置边界必须刷新活动提示窗为已过期")
            .contains("warningPopupService.expireBefore(");
    }

    /**
     * 同级持续（引擎处于 FIRING）必须刷新提示窗的最后更新时间。
     */
    @Test
    void firingStateRefreshesPopupLatestUpdateTime() {
        String apply = stripComments(method(read(IMPL), "private void applyDecision("));

        assertThat(apply)
            .as("同级持续必须刷新提示窗，否则最后更新时间永远停在本轮开窗时刻")
            .contains("warningPopupService.onRiskRefresh(");
        assertThat(apply)
            .as("刷新必须发生在 FIRING 分支内")
            .contains("GisWaterQualityRulePhaseEnum.FIRING");
    }

    /**
     * 三级超标阈值必须支持定值优先。
     */
    @Test
    void severeThresholdPrefersConfiguredFixedValue() {
        String method = stripComments(method(read(IMPL), "private Double severeThreshold("));

        assertThat(method)
            .as("电导率三级改为定值 1000 后，判定必须优先取规则表定值")
            .contains("rule.getThresholdValue()");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 读取源码。
     *
     * @param path 相对路径
     * @return 源码
     */
    private static String read(String path) {
        try {
            return Files.readString(repositoryRoot().resolve(path));
        } catch (IOException e) {
            throw new IllegalStateException("读取源码失败：" + path, e);
        }
    }

    /**
     * 取出方法体（从签名到下一个同级方法的第一个大括号前的 {@code /**} 注释）。
     *
     * @param source 源码
     * @param signature 方法签名前缀
     * @return 方法体文本
     */
    private static String method(String source, String signature) {
        int start = source.indexOf(signature);
        assertThat(start).as("未找到方法 %s", signature).isGreaterThanOrEqualTo(0);
        int brace = source.indexOf('{', start);
        int depth = 0;
        for (int i = brace; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(start, i + 1);
                }
            }
        }
        return source.substring(start);
    }

    /**
     * 剥掉行注释与块注释。
     *
     * @param text 文本
     * @return 去注释文本
     */
    private static String stripComments(String text) {
        return text.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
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
