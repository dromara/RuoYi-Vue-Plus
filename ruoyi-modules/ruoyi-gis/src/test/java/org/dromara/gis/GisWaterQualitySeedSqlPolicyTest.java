package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 污水实时监测接入种子脚本的策略测试。
 *
 * <p>守住三件事：脚本是幂等新增语义、站点与采集任务一一对应、以及凭据绝不出现在脚本里。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualitySeedSqlPolicyTest {

    /** 种子脚本相对仓库根的路径。 */
    private static final String SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-pull-acquisition.sql";

    /** 基础脚本相对仓库根的路径：全新安装走这份，字典取值可来自其中。 */
    private static final String BASE_SCRIPT = "script/sql/gis.sql";

    /** 站点数量，与平台污水实时数据视图一致。 */
    private static final int STATION_COUNT = 49;

    /** 指标数量：流量、COD、氨氮、TOC、PH、总磷。 */
    private static final int METRIC_COUNT = 6;

    /**
     * 脚本中不得出现平台口令或任何明文凭据。
     *
     * <p>种子脚本只建配置骨架，口令由管理员在接入配置页录入一次。
     * 与既有 `HTTP_GENERIC_JSON` / `HJ212_2017_TCP` 两条配置的做法一致，
     * 避免平台凭据随脚本进入版本库。</p>
     */
    @Test
    void seedScriptMustNotCarryCredentials() {
        String sql = read();

        assertThat(sql)
            .as("脚本不得出现平台口令")
            .doesNotContain("qjjkq@2020")
            .doesNotContain("123456789");
        assertThat(sql)
            .as("auth_config 必须留空，由管理端录入")
            .containsPattern("(?s)auth_type,\\s*auth_config.*?'PASSWORD',\\s*null");
        assertThat(sql)
            .as("凭据不进脚本的原因必须写在脚本注释里，避免后人「顺手补上」")
            .contains("凭据不在本脚本中");
    }

    /**
     * 所有插入都是判重新增，重复执行不会改写既有行。
     *
     * <p>这条很关键：运维后续会把经纬度、预警阈值补到这些行上，
     * 如果脚本用删了重插的写法，重跑一次就会把人工数据抹掉。</p>
     */
    @Test
    void everyInsertIsIdempotentAndNonDestructive() {
        String sql = readCode();

        int inserts = count(sql, "(?i)insert into ");
        int guarded = count(sql, "(?i)where not exists");
        int dictInserts = count(sql, "(?i)insert into sys_dict_data");
        // 字典行用 values 直插并前置 delete，其余业务行一律 where not exists 判重。
        assertThat(dictInserts).as("脚本应写入协议/品牌/型号三类字典").isGreaterThanOrEqualTo(4);
        assertThat(guarded)
            .as("除字典外的每条 insert 都必须带 where not exists 判重")
            .isEqualTo(inserts - dictInserts);
        assertThat(sql)
            .as("不得出现对业务表的 delete，避免清掉运维补录的数据")
            .doesNotContain("delete from gis_monitor_device")
            .doesNotContain("delete from gis_device_collect_task")
            .doesNotContain("delete from gis_device_metric_config")
            .doesNotContain("delete from gis_device_access_config");
    }

    /**
     * 站点行引用的设备类型、品牌、型号、协议都必须在字典里有对应取值。
     *
     * <p>这类遗漏的表现是「数据插进去了，但管理端对应下拉框选不到该值」，
     * 排查时极易误判成前端问题 —— 本次接入就漏过品牌、型号，
     * 以及「设备接入配置」页专用的那套协议字典（协议类型在项目里是两套字典）。</p>
     *
     * <p>取值可以来自本增量脚本，也可以来自基础脚本 `script/sql/gis.sql`，
     * 两者任一命中即视为已声明，避免对既有取值误报。</p>
     */
    @Test
    void everyValueUsedBySeededRowsHasADictionaryEntry() {
        String dictCorpus = readCode(SCRIPT) + "\n" + readCode(BASE_SCRIPT);

        // 锚定到站点插入语句，避免命中指标行里形如 'COD', 'COD' 的「编码=名称」取值。
        // 取值前缀：device_id（数字）、dept_id（数字）、device_code、device_name（各一段引号字符串）。
        Matcher rows = Pattern.compile(
            "insert into gis_monitor_device\\s*\\([^)]*\\)\\s*select\\s+\\d+,\\s*\\d+,\\s*'[^']*',\\s*'[^']*',"
                + "\\s*'([A-Z_]+)',\\s*'([A-Z0-9_]+)',\\s*'([A-Z0-9_]+)',\\s*'([A-Z0-9_]+)',")
            .matcher(readCode(SCRIPT));
        Map<String, Set<String>> used = new LinkedHashMap<>();
        int matched = 0;
        while (rows.find()) {
            matched++;
            used.computeIfAbsent("gis_device_type", k -> new LinkedHashSet<>()).add(rows.group(1));
            used.computeIfAbsent("gis_device_brand", k -> new LinkedHashSet<>()).add(rows.group(2));
            used.computeIfAbsent("gis_device_model", k -> new LinkedHashSet<>()).add(rows.group(3));
            // 设备行的协议取值，两套协议字典都要覆盖：
            // 监测设备页读 gis_device_protocol_type，接入配置页读 gis_device_access_protocol。
            used.computeIfAbsent("gis_device_access_protocol", k -> new LinkedHashSet<>()).add(rows.group(4));
            used.computeIfAbsent("gis_device_protocol_type", k -> new LinkedHashSet<>()).add(rows.group(4));
        }

        assertThat(matched).as("应能定位到全部站点行").isEqualTo(STATION_COUNT);
        used.forEach((dictType, values) -> values.forEach(value ->
            assertThat(dictCorpus)
                .as("字典 %s 缺少取值 %s，管理端将选不到该值", dictType, value)
                .contains("'" + value + "', '" + dictType + "'")));
    }

    /**
     * 站点数量、采集任务数量与指标配置数量符合接入规模。
     */
    @Test
    void seedsExpectedNumberOfStationsMetricsAndTasks() {
        String sql = readCode();

        assertThat(count(sql, "(?i)insert into gis_monitor_device"))
            .as("站点数应与平台污水实时数据视图一致")
            .isEqualTo(STATION_COUNT);
        assertThat(count(sql, "(?i)insert into gis_device_collect_task"))
            .as("一设备一任务")
            .isEqualTo(STATION_COUNT);
        assertThat(count(sql, "(?i)insert into gis_device_metric_config"))
            .as("49 个站点共用一组指标配置，无需按站点重复")
            .isEqualTo(METRIC_COUNT);
    }

    /**
     * 采集任务的 device_id 必须与站点的 device_id 一一对应。
     *
     * <p>两边各写一遍 ID，很容易出现错位；错位的表现是采集任务指向了别的站点，
     * 数据静默写到错误的设备上。</p>
     */
    @Test
    void collectTaskDeviceIdsMatchStationIds() {
        String sql = readCode();

        assertThat(extractIds(sql, "(?s)insert into gis_monitor_device\\s*\\([^)]*\\)\\s*select (\\d+)"))
            .as("站点 ID 集合")
            .isNotEmpty();
        var stationIds = extractIds(sql, "(?s)insert into gis_monitor_device\\s*\\([^)]*\\)\\s*select (\\d+)");
        var taskDeviceIds = extractIds(sql, "(?s)insert into gis_device_collect_task\\s*\\([^)]*\\)\\s*select \\d+,[^,]+,[^,]+,\\s*(\\d+)");

        assertThat(taskDeviceIds)
            .as("每个采集任务都必须指向一个已定义的站点")
            .hasSize(STATION_COUNT)
            .isSubsetOf(stationIds);
    }

    /**
     * 站点与任务所引用的接入配置必须在同一脚本中定义。
     */
    @Test
    void devicesReferenceTheSeededAccessConfig() {
        String sql = readCode();

        Matcher configId = Pattern.compile("(?i)insert into gis_device_access_config\\s*\\([^)]*\\)\\s*select (\\d+)").matcher(sql);
        assertThat(configId.find()).as("脚本必须定义接入配置").isTrue();
        String accessConfigId = configId.group(1);

        assertThat(count(sql, "\\b" + accessConfigId + "\\b"))
            .as("接入配置 ID 应被站点与采集任务共同引用")
            .isGreaterThanOrEqualTo(1 + STATION_COUNT * 2);
    }

    /**
     * 回填语句只能补空值，不允许覆盖运维已经录入的值。
     *
     * <p>脚本里出现 update 本身是合理的（先在库里跑的存量站点需要回填园区与安装日期），
     * 但必须带 `is null` 守卫。少了守卫的 update 会在每次重跑时把运维补录的
     * 经纬度、预警阈值等字段抹平 —— 这类事故很难在代码评审阶段发现。</p>
     */
    @Test
    void backfillUpdatesOnlyTouchNullColumns() {
        String sql = readCode();

        Matcher updates = Pattern.compile(
            "(?is)update\\s+([a-z_]+)\\s+set\\s+(.*?)\\s+where\\s+(.*?);").matcher(sql);
        List<String> guardedTables = new ArrayList<>();        while (updates.find()) {
            String table = updates.group(1);
            guardedTables.add(table);
            assertThat(updates.group(3))
                .as("update %s 的 where 必须带 is null 守卫，否则重跑会覆盖运维补录的数据", table)
                .containsIgnoringCase("is null");
        }

        assertThat(guardedTables)
            .as("园区与安装日期各一条回填语句")
            .containsOnly("gis_monitor_device")
            .hasSizeGreaterThanOrEqualTo(2);
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 读取种子脚本内容。
     *
     * @return 脚本内容
     */
    private static String read() {
        return read(SCRIPT);
    }

    /**
     * 读取指定 SQL 脚本内容。
     *
     * @param relativePath 相对仓库根的路径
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
     * 读取去掉注释后的脚本正文。
     *
     * <p>计数类断言必须基于正文：脚本注释里也会出现 `where not exists` 这类字样，
     * 不剥离注释会导致计数虚高。</p>
     *
     * @return 去掉 `--` 注释行的脚本正文
     */
    private static String readCode() {
        return readCode(SCRIPT);
    }

    /**
     * 读取指定脚本去掉注释后的正文。
     *
     * @param relativePath 相对仓库根的路径
     * @return 去掉 `--` 注释行的脚本正文
     */
    private static String readCode(String relativePath) {
        return read(relativePath).lines()
            .filter(line -> !line.stripLeading().startsWith("--"))
            .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
            .toString();
    }

    /**
     * 统计匹配次数。
     *
     * @param text  原文本
     * @param regex 正则
     * @return 次数
     */
    private static int count(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }

    /**
     * 按正则提取全部捕获组内容为集合。
     *
     * @param text  原文本
     * @param regex 带一个捕获组的正则
     * @return 捕获内容集合
     */
    private static java.util.Set<String> extractIds(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        java.util.Set<String> ids = new java.util.LinkedHashSet<>();
        while (m.find()) {
            ids.add(m.group(1));
        }
        return ids;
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
