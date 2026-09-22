package org.dromara.gis;

import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.GisWaterQualityWarningParam;
import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警规则引擎增量脚本的策略测试。
 *
 * <p>守住四件事：脚本幂等且不破坏既有表、新增枚举取值都有字典条目、
 * 实体字段与建表列一一对应、以及不引入 MySQL 保留字。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningSqlPolicyTest {

    /** 增量脚本相对仓库根的路径。 */
    private static final String SCRIPT = "script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql";

    /**
     * 脚本中的每条 insert 都必须带判重，禁止删了重插。
     */
    @Test
    void everyInsertIsIdempotentAndNonDestructive() {
        String sql = readCode();

        int inserts = count(sql, "(?i)insert into ");
        int guarded = count(sql, "(?i)where not exists");
        assertThat(inserts).as("脚本应写入 8 条字典取值 + 23 条算法参数").isEqualTo(31);
        assertThat(guarded)
            .as("每条 insert 都必须带 where not exists 判重")
            .isEqualTo(inserts);
        assertThat(sql)
            .as("不得出现任何 delete，避免清掉既有数据")
            .doesNotContainIgnoringCase("delete from");
    }

    /**
     * 两张新表都用 {@code create table if not exists} 建，可重复执行。
     */
    @Test
    void newTablesUseCreateIfNotExists() {
        String sql = readCode();

        assertThat(sql).contains("create table if not exists gis_water_quality_threshold");
        assertThat(sql).contains("create table if not exists gis_water_quality_warning_state");
        assertThat(sql).contains("create table if not exists gis_water_quality_warning_param");
        assertThat(count(sql, "(?i)create table ")).isEqualTo(3);
        assertThat(sql)
            .as("不得出现 drop table / truncate，重跑不能毁数据")
            .doesNotContainIgnoringCase("drop table")
            .doesNotContainIgnoringCase("truncate ");
    }

    /**
     * 给 {@code gis_warning_rule} 加列前必须同时判断表存在与列不存在。
     *
     * <p>该表的建表语句不在 {@code script/sql/} 中（只存在于需求文档里），
     * 因此不能假设它一定存在；而列判重保证重跑不会报 duplicate column。</p>
     */
    @Test
    void alterOnSharedTableGuardsBothTableAndColumn() {
        String sql = readCode();

        int alters = count(sql, "(?i)add column ");
        assertThat(alters).as("应新增 3 列").isEqualTo(3);
        assertThat(count(sql, "information_schema\\.tables"))
            .as("每次加列都要先判断目标表存在")
            .isEqualTo(alters);
        assertThat(count(sql, "(?i)prepare stmt from @sql"))
            .as("每次加列/删列都要走 prepare/execute 幂等范式")
            .isEqualTo(alters + count(sql, "(?i)drop column "));
    }

    /**
     * 删列必须是幂等的守卫式删除。
     *
     * <p>实现期决定去掉 {@code flat_count}（确认与恢复各一个计数器即可）。该表是本变更新建的，
     * 但已经跑过早期版本脚本的库仍然带着这一列，因此需要一个「存在才删」的守卫段。</p>
     */
    @Test
    void dropColumnIsGuarded() {
        String sql = readCode();

        int drops = count(sql, "(?i)drop column ");
        assertThat(drops).as("应去掉 flat_count 一列").isEqualTo(1);
        assertThat(sql)
            .as("删列必须先查列是否存在")
            .contains("column_name = 'flat_count'");
        assertThat(sql)
            .as("实体侧不应再声明 flatCount")
            .doesNotContain("flat_count int");
    }

    /**
     * 新增的每个水质规则条件类型都必须在脚本里有字典条目。
     *
     * <p>这类遗漏的表现是「引擎报得出警，但管理端下拉框选不到该条件类型」，
     * 排查时极易误判成前端问题。本次以枚举为准反向校验，防止「加了枚举忘了字典」。</p>
     */
    @Test
    void everyWaterQualityConditionTypeHasADictionaryEntry() {
        String sql = readCode();

        List<String> codes = new ArrayList<>();
        for (GisWarningConditionTypeEnum item : GisWarningConditionTypeEnum.values()) {
            if (GisWarningConditionTypeEnum.isWaterQualityRule(item.getCode())) {
                codes.add(item.getCode());
                assertThat(sql)
                    .as("字典 gis_warning_condition_type 缺少取值 %s", item.getCode())
                    .contains("'" + item.getCode() + "', 'gis_warning_condition_type'");
            }
        }
        assertThat(codes)
            .as("水质规则条件类型应为 6 个")
            .hasSize(6)
            .containsExactlyInAnyOrder("WATER_LEVEL_ABNORMAL", "DEVICE_VALUE_ABNORMAL", "SEVERE_EXCEED",
                "LEVEL2_BREACH", "RISING_RISK", "DIRECT_BREACH");
    }

    /**
     * 自动恢复终态必须有字典条目。
     */
    @Test
    void autoRecoveredStatusHasADictionaryEntry() {
        String sql = readCode();

        String code = GisWarningStatusEnum.AUTO_RECOVERED.getCode();
        assertThat(sql)
            .as("字典 gis_warning_status 缺少取值 %s", code)
            .contains("'" + code + "', 'gis_warning_status'");
    }

    /**
     * 「已过期」终态必须有字典条目。
     *
     * <p>与自动恢复同理：状态要能被人读懂，就必须有字典文案，否则列表上显示原始码。</p>
     */
    @Test
    void expiredStatusHasADictionaryEntry() {
        String sql = readCode();

        String code = GisWarningStatusEnum.EXPIRED.getCode();
        assertThat(sql)
            .as("字典 gis_warning_status 缺少取值 %s", code)
            .contains("'" + code + "', 'gis_warning_status'");
    }

    /**
     * 字典取值不得重复插入同一 (dict_type, dict_value)。
     */
    @Test
    void dictionaryValuesAreUniqueWithinTheScript() {
        String sql = readCode();

        // 取值允许含数字（如 LEVEL2_BREACH），因此不能用 [A-Z_]+
        Matcher rows = Pattern.compile("'([A-Z0-9_]+)', '(gis_warning_(?:condition_type|status))'").matcher(sql);
        List<String> keys = new ArrayList<>();
        while (rows.find()) {
            keys.add(rows.group(2) + ":" + rows.group(1));
        }
        // 8 条预警状态（含本次新增的 EXPIRED）
        assertThat(keys).hasSize(8).doesNotHaveDuplicates();
    }

    /**
     * 两张新表的列必须覆盖实体声明与 {@code BaseEntity} 的全部字段。
     *
     * <p>本次实测踩到过这类问题：{@code last_value} 是 MySQL 8 保留字，
     * 而 MyBatis-Plus 生成的 SQL 不给列名加反引号，字段名一旦与保留字相撞就会运行期报错。
     * 这里以实体为准反向校验建表列，并把保留字检查一并固定下来。</p>
     */
    @Test
    void tableColumnsCoverEntityFields() {
        String sql = readCode();

        assertThat(missingColumns(sql, GisWaterQualityThreshold.class))
            .as("gis_water_quality_threshold 的建表列应覆盖实体全部字段")
            .isEmpty();
        assertThat(missingColumns(sql, GisWaterQualityWarningState.class))
            .as("gis_water_quality_warning_state 的建表列应覆盖实体全部字段")
            .isEmpty();
        assertThat(missingColumns(sql, GisWaterQualityWarningParam.class))
            .as("gis_water_quality_warning_param 的建表列应覆盖实体全部字段")
            .isEmpty();
    }

    /**
     * 建表语句不得使用 MySQL 保留字作为裸列名。
     */
    @Test
    void reservedWordsAreNotUsedAsColumnNames() {
        String sql = readCode();

        assertThat(sql)
            .as("last_value 是 MySQL 8 保留字，且 MyBatis-Plus 不会给列名加反引号")
            .doesNotContain("last_value ")
            .doesNotContain("last_value,");
        assertThat(sql)
            .as("实体侧应改用 last_point_value")
            .contains("last_point_value");
    }

    /**
     * 脚本不得包含凭据或密钥。
     */
    @Test
    void scriptCarriesNoCredentials() {
        String sql = read();

        assertThat(sql)
            .doesNotContain("password")
            .doesNotContain("secret")
            .doesNotContain("muniu@2022");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 找出实体字段在脚本中缺失的列名。
     *
     * @param sql 去掉注释的脚本正文
     * @param entityType 实体类型
     * @return 缺失的列名
     */
    private static List<String> missingColumns(String sql, Class<?> entityType) {
        List<String> missing = new ArrayList<>();
        for (String column : declaredColumns(entityType)) {
            if (!sql.contains(column + " ")) {
                missing.add(column);
            }
        }
        return missing;
    }

    /**
     * 取实体自身字段与继承字段对应的列名（驼峰转下划线）。
     *
     * @param entityType 实体类型
     * @return 列名列表
     */
    private static List<String> declaredColumns(Class<?> entityType) {
        List<String> columns = new ArrayList<>();
        Class<?> current = entityType;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                columns.add(toSnakeCase(field.getName()));
            }
            current = current.getSuperclass();
        }
        return columns;
    }

    /**
     * 驼峰转下划线。
     *
     * @param name 驼峰名
     * @return 下划线名
     */
    private static String toSnakeCase(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    /**
     * 读取脚本内容。
     *
     * @return 脚本内容
     */
    private static String read() {
        Path script = repositoryRoot().resolve(SCRIPT);
        assertThat(Files.isRegularFile(script)).as("脚本必须存在：%s", SCRIPT).isTrue();
        try {
            return Files.readString(script);
        } catch (Exception e) {
            throw new IllegalStateException("读取脚本失败: " + SCRIPT, e);
        }
    }

    /**
     * 读取去掉注释后的脚本正文。
     *
     * @return 去掉 `--` 注释行的脚本正文
     */
    private static String readCode() {
        return read().lines()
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
