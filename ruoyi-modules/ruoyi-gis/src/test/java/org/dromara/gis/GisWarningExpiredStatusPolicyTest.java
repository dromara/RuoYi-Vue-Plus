package org.dromara.gis;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 「已过期」终态与跨周期关闭的策略测试。
 *
 * <p>守住四件事：</p>
 * <ol>
 *   <li>{@code EXPIRED} 枚举存在，且落在既有未闭环集合之外（因此筛选与统计无需改动）；</li>
 *   <li>关闭方法只作用于水质预警 + 未闭环三条 + 边界之前，不覆盖既有终态；</li>
 *   <li>关闭写入的是 {@code EXPIRED} 且 {@code close_time} 取边界时刻（不是当前时刻）；</li>
 *   <li>字典脚本含该取值且带判重（否则列表显示原始码）。</li>
 * </ol>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningExpiredStatusPolicyTest {

    /** 预警记录 Mapper 相对仓库根的路径。 */
    private static final String MAPPER =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRecordMapper.java";

    /** 引擎脚本相对仓库根的路径（字典取值落在其中）。 */
    private static final String SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql";

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, GisWarningRecord.class);
    }

    /**
     * 终态枚举存在，且不在未闭环集合内。
     */
    @Test
    void expiredIsATerminalStatusOutsideTheOpenSet() {
        assertThat(GisWarningStatusEnum.EXPIRED.getCode()).isEqualTo("EXPIRED");
        assertThat(GisWarningStatusEnum.EXPIRED.getInfo()).isEqualTo("已过期");
        assertThat(GisWarningStatusEnum.isValid("EXPIRED")).isTrue();
    }

    /**
     * 未闭环白名单不得因为新增状态而被改动。
     *
     * <p>这是「新增状态改动面最小」的核心理由：白名单不含 {@code EXPIRED}，
     * 因此列表默认筛选、看板未处置统计与单条操作的状态判断都不需要改。</p>
     */
    @Test
    void openSetStaysUnchangedAndExcludesExpired() {
        String mapper = read(MAPPER);

        assertThat(mapper)
            .as("未闭环集合应保持三条")
            .contains("GisWarningStatusEnum.PENDING.getCode(),\n                GisWarningStatusEnum.PROCESSING.getCode(),\n                GisWarningStatusEnum.PROCESSED.getCode())");
        assertThat(mapper)
            .as("看板未处置统计不得把 EXPIRED 计入")
            .contains("\"PENDING\", \"PROCESSING\"");
        assertThat(mapper)
            .as("EXPIRED 只能作为写入目标出现，绝不能进入未闭环过滤集合")
            .doesNotContain("GisWarningStatusEnum.EXPIRED.getCode(),\n                GisWarningStatusEnum.PROCESSING");
    }

    /**
     * 关闭方法的条件与写入值必须完整正确。
     *
     * <p>⚠️ 必须调用<b>真实实现</b>抽取出来的 {@code expireOpenWarningsWrapper}，
     * 而不是在测试里复制一份等价 wrapper——后者验证的是复制品，把实现里的
     * {@code EXPIRED} 改成 {@code CLOSED} 测试依然全绿（实测踩到过这种假绿）。</p>
     */
    @Test
    void expireWrapperTargetsOnlyOpenWaterQualityWarningsBeforeCutoff() {
        LocalDateTime cutoff = LocalDateTime.of(2026, 9, 21, 0, 0);
        LambdaUpdateWrapper<GisWarningRecord> wrapper =
            GisWarningRecordMapper.expireOpenWarningsWrapper(cutoff);

        assertThat(wrapper.getSqlSet())
            .as("SET 子句必须写入 warning_status / close_time / remark 三项")
            .contains("warning_status")
            .contains("close_time")
            .contains("remark");

        assertThat(wrapper.getParamNameValuePairs().values())
            .as("写入的目标状态必须是 EXPIRED，而不是 CLOSED——关单来源要可辨")
            .contains(GisWarningStatusEnum.EXPIRED.getCode())
            .doesNotContain(GisWarningStatusEnum.CLOSED.getCode())
            .as("不得写自动恢复状态")
            .doesNotContain(GisWarningStatusEnum.AUTO_RECOVERED.getCode());

        assertThat(wrapper.getSqlSegment())
            .as("只关水质预警")
            .contains("warning_type")
            .as("按处置状态过滤")
            .contains("warning_status")
            .as("以触发时间为界")
            .contains("trigger_time");
        assertThat(wrapper.getParamNameValuePairs().values())
            .as("条件必须覆盖三个未闭环状态，缺一个就会漏关")
            .contains(GisWarningStatusEnum.PENDING.getCode(),
                GisWarningStatusEnum.PROCESSING.getCode(),
                GisWarningStatusEnum.PROCESSED.getCode())
            .as("条件里不得出现 CLOSED / FALSE_POSITIVE / AUTO_RECOVERED，否则会覆盖既有终态")
            .doesNotContain(GisWarningStatusEnum.CLOSED.getCode(),
                GisWarningStatusEnum.FALSE_POSITIVE.getCode(),
                GisWarningStatusEnum.AUTO_RECOVERED.getCode());
        assertThat(wrapper.getParamNameValuePairs().values())
            .as("必须带 WATER_QUALITY 限定，避免把设备状态类预警一并关掉")
            .contains("WATER_QUALITY");
    }

    /**
     * close_time 必须取边界时刻，且不得引用处置轨迹。
     */
    @Test
    void closeTimeUsesCutoffNotNow() {
        LocalDateTime cutoff = LocalDateTime.of(2026, 9, 21, 0, 0);
        LambdaUpdateWrapper<GisWarningRecord> wrapper =
            GisWarningRecordMapper.expireOpenWarningsWrapper(cutoff);

        assertThat(wrapper.getParamNameValuePairs().values())
            .as("close_time 必须绑定传入的边界时刻，使「何时被跨周期关闭」可回溯")
            .contains(cutoff);

        String mapper = read(MAPPER);
        int methodStart = mapper.indexOf("default int expireOpenWarningsBefore(");
        assertThat(methodStart).as("关闭方法必须存在").isGreaterThanOrEqualTo(0);
        String body = mapper.substring(methodStart, mapper.indexOf("\n    }", methodStart));
        assertThat(body)
            .as("不得用当前时刻——那会让关闭时间随评估轮次漂移")
            .doesNotContain("LocalDateTime.now()");
        assertThat(body)
            .as("不得引用处置轨迹表，周期关闭是系统行为")
            .doesNotContain("GisWarningProcessRecord")
            .doesNotContain("processRecordMapper");
    }

    /**
     * 幂等护栏：截止点为 null 时不得执行更新。
     */
    @Test
    void nullCutoffDoesNotUpdate() {
        String mapper = read(MAPPER);
        int methodStart = mapper.indexOf("default int expireOpenWarningsBefore(");
        assertThat(methodStart).as("关闭方法必须存在").isGreaterThanOrEqualTo(0);
        String body = mapper.substring(methodStart, mapper.indexOf("\n    }", methodStart));

        assertThat(body)
            .as("截止点为空时必须直接返回，否则会退化成「无时间条件地关闭全部未闭环记录」")
            .contains("if (cutoff == null)")
            .contains("return 0;");
    }

    /**
     * 字典脚本必须有该取值且带判重。
     */
    @Test
    void expiredHasADictionaryEntryWithIdempotentGuard() {
        String script = read(SCRIPT);

        assertThat(script)
            .as("字典缺少 EXPIRED 会让列表显示原始码")
            .contains("'EXPIRED', 'gis_warning_status'");
        assertThat(script)
            .as("脚本必须可重复执行")
            .contains("select 1 from sys_dict_data where dict_type = 'gis_warning_status' and dict_value = 'EXPIRED'");
    }

    // ------------------------------------------------------------------ 辅助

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
