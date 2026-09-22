package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警自动恢复的策略测试。
 *
 * <p>自动恢复是「引擎自己把报警关掉」，它必须与人工处置在数据上完全可分，
 * 否则处置轨迹会失真、未闭环统计会失真。这条约束是<b>不存在某段代码</b>，
 * 用行为测试很难表达（要装配 9 个依赖才能断言「没调用某个 Mapper」），
 * 因此改为对源码做契约断言——这与仓库里既有的 {@code *PolicyTest} 一致。</p>
 *
 * <p>守住四件事：</p>
 * <ol>
 *   <li>不写 {@code gis_warning_process_record}：自动恢复不是人工处置动作。</li>
 *   <li>只更新状态 / 关闭时间 / 备注三个字段，不触碰触发次数等计数列。</li>
 *   <li>用 {@code AUTO_RECOVERED} 这个新终态，不复用人工关闭的 {@code CLOSED}。</li>
 *   <li>新终态落在既有「未闭环」硬编码集合之外，因此既有查询一行都不用改。</li>
 * </ol>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityAutoRecoverPolicyTest {

    /** 水质报警评估实现相对仓库根的路径。 */
    private static final String IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWaterQualityWarningServiceImpl.java";

    /** 预警记录 Mapper 相对仓库根的路径。 */
    private static final String RECORD_MAPPER =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java";

    /**
     * 自动恢复不得写入处置轨迹。
     *
     * <p>一旦写了，运维在处置记录里会看到「系统自动关闭」这一条，
     * 无法与真实的人工处置区分；而 {@code CLOSED} 的既有联动分支也会被意外触发。</p>
     */
    @Test
    void autoRecoverNeverWritesAProcessRecord() {
        String source = read(IMPL);

        assertThat(source)
            .as("自动恢复不得引用处置记录 Mapper")
            .doesNotContain("GisWarningProcessRecordMapper")
            .doesNotContain("GisWarningProcessRecord ");
        assertThat(count(source, "procedureRecordMapper"))
            .as("不得出现处置记录 Mapper 的字段或调用")
            .isZero();
    }

    /**
     * 自动恢复只更新状态、关闭时间与备注。
     */
    @Test
    void autoRecoverUpdatesOnlyStatusCloseTimeAndRemark() {
        String close = extractCloseWarning(read(IMPL));

        assertThat(close).contains("setWarningStatus");
        assertThat(close).contains("setCloseTime");
        assertThat(close).contains("setRemark");
        // warningId 是定位用的主键，不算业务字段
        assertThat(count(close, "record\\.set"))
            .as("除主键外只应写 3 个业务字段")
            .isEqualTo(4);
        assertThat(close)
            .as("自动恢复不得改触发计数相关列")
            .doesNotContain("setTriggerCount")
            .doesNotContain("setLatestTriggerTime");
        assertThat(close)
            .as("恢复是更新既有记录，不得新插入一条")
            .contains("updateById")
            .doesNotContain("insert(");
    }

    /**
     * 自动恢复使用新终态，且恢复后清空待闭环指针。
     */
    @Test
    void autoRecoverUsesItsOwnTerminalStatusAndClearsTheOpenPointer() {
        String close = extractCloseWarning(read(IMPL));

        assertThat(close)
            .as("必须使用自动恢复终态")
            .contains("GisWarningStatusEnum.AUTO_RECOVERED.getCode()");
        assertThat(close)
            .as("不得复用人工关闭的 CLOSED——它带有人工处置语义")
            .doesNotContain("GisWarningStatusEnum.CLOSED");
        assertThat(close)
            .as("恢复后必须清空 openWarningId，否则该规则再也开不出新单")
            .contains("setOpenWarningId(null)");
    }

    /**
     * 新终态必须落在既有「未闭环」硬编码集合之外。
     *
     * <p>这是本变更为什么选新终态而不复用 CLOSED 的核心理由：未闭环集合是硬编码的
     * {@code ('PENDING','PROCESSING','PROCESSED')}，新取值天然不在其中，
     * 因此列表默认过滤、未闭环统计等既有查询一行都不需要改。</p>
     */
    @Test
    void newTerminalStatusStaysOutOfTheHardcodedOpenSet() {
        // ⚠️ 必须剥掉注释再断言：Mapper 的 Javadoc 会顺带解释「哪些终态不被覆盖」，
        // 朴素 contains 会把文档里的 AUTO_RECOVERED 误判成进入了查询条件
        // （本变更新增 EXPIRED 时实测踩到）。
        String mapper = stripComments(read(RECORD_MAPPER));

        assertThat(mapper).contains("\"PENDING\", \"PROCESSING\", \"PROCESSED\"");
        assertThat(mapper)
            .as("未闭环集合不得被改动，AUTO_RECOVERED 应天然落在集合外")
            .doesNotContain("AUTO_RECOVERED");
        assertThat(mapper)
            .as("未处置统计同样不应计入自动恢复的记录")
            .contains("countUnhandled")
            .doesNotContain("\"AUTO_RECOVERED\"");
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

    // ------------------------------------------------------------------ 辅助

    /**
     * 截取 {@code closeWarning} 方法的方法体。
     *
     * @param source 源码
     * @return 方法体文本；未找到时返回空串以使断言失败
     */
    private static String extractCloseWarning(String source) {
        int start = source.indexOf("private void closeWarning(");
        if (start < 0) {
            return "";
        }
        int end = source.indexOf("\n    }", start);
        return end < 0 ? source.substring(start) : source.substring(start, end);
    }

    /**
     * 统计匹配次数。
     *
     * @param text 原文本
     * @param regex 正则
     * @return 次数
     */
    private static int count(String text, String regex) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(regex).matcher(text);
        int n = 0;
        while (matcher.find()) {
            n++;
        }
        return n;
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
