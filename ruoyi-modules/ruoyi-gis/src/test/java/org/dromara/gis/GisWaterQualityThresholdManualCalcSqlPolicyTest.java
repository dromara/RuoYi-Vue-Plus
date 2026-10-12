package org.dromara.gis;

import org.dromara.gis.domain.GisWaterQualityThresholdSample;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 阈值手动计算与样本明细增量脚本的策略测试。
 *
 * <p>守住四件事：新表可重复执行、{@code calc_mode} 走守卫式加列（既有表不会被
 * {@code create table if not exists} 跳过）、实体字段与建表列一一对应、菜单权限点在控制器上有声明。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityThresholdManualCalcSqlPolicyTest {

    /** 增量脚本相对仓库根的路径。 */
    private static final String SCRIPT =
        "script/sql/update/2026-10-12-gis-water-quality-threshold-manual-calc.sql";

    /** 阈值控制器相对仓库根的路径。 */
    private static final String CONTROLLER =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisWaterQualityThresholdController.java";

    /**
     * 新表与加列都走「判重 + prepare/execute」的幂等范式。
     */
    @Test
    void migrationIsIdempotentAndGuarded() {
        String sql = readCode();

        assertThat(sql).contains("create table if not exists gis_water_quality_threshold_sample");
        assertThat(sql)
            .as("加列前必须判断目标表存在")
            .contains("information_schema.tables")
            .contains("table_name = 'gis_water_quality_threshold'");
        assertThat(sql)
            .as("加列前必须判断列不存在")
            .contains("information_schema.columns")
            .contains("column_name = 'calc_mode'");
        assertThat(sql)
            .as("加列必须走 prepare/execute")
            .contains("prepare stmt from @sql")
            .contains("execute stmt");
        assertThat(sql)
            .as("不得出现破坏性语句")
            .doesNotContainIgnoringCase("drop table")
            .doesNotContainIgnoringCase("truncate ");
    }

    /**
     * 每条 insert 都必须带判重，避免重跑重复写入菜单与授权。
     */
    @Test
    void everyInsertIsIdempotent() {
        String sql = readCode();

        int inserts = count(sql, "(?i)insert into ");
        int guarded = count(sql, "(?i)(where|and) not exists");
        assertThat(inserts).isEqualTo(3);
        assertThat(guarded).isEqualTo(inserts);
    }

    /**
     * 样本明细建表列必须覆盖实体声明与 {@code BaseEntity} 的全部字段。
     */
    @Test
    void sampleTableColumnsCoverEntityFields() {
        String sql = readCode();

        List<String> missing = new ArrayList<>();
        for (Field field : allFields(GisWaterQualityThresholdSample.class)) {
            String column = camelToSnake(field.getName());
            if (!sql.contains(column + " ")) {
                missing.add(column);
            }
        }
        assertThat(missing).as("建表列应覆盖实体全部字段").isEmpty();
    }

    /**
     * 新表与阈值表的中文注释齐备。
     */
    @Test
    void tableAndColumnsHaveChineseComments() {
        String sql = readCode();

        assertThat(sql).contains("comment='水质自适应阈值计算样本明细表'");
        assertThat(sql)
            .as("calc_mode 加列必须带中文注释")
            .contains("comment ''计算方式：AUTOMATIC 自动 / MANUAL 手动''");
        assertThat(sql)
            .as("关键列都应有中文注释")
            .contains("comment '采样值'")
            .contains("comment '是否参与T2阈值统计：1是，0否'")
            .contains("comment '未参与原因");
    }

    /**
     * 脚本里登记的两个权限点都必须在阈值控制器上有对应声明。
     */
    @Test
    void everyMenuPermissionIsDeclaredOnController() {
        String sql = readCode();
        String controllers = read(CONTROLLER);

        List<String> perms = new ArrayList<>();
        Matcher matcher = Pattern.compile("perms = '((?:gis):[A-Za-z]+:[A-Za-z]+)'").matcher(sql);
        while (matcher.find()) {
            perms.add(matcher.group(1));
        }
        assertThat(perms)
            .as("脚本应登记 2 个权限点")
            .hasSize(2)
            .containsExactlyInAnyOrder("gis:waterQualityThreshold:manualCalc", "gis:waterQualityThreshold:sample");
        for (String perm : perms) {
            assertThat(controllers)
                .as("控制器未声明权限点 %s", perm)
                .contains("\"" + perm + "\"");
        }
    }

    /**
     * 收集类及其父类的全部声明字段。
     *
     * @param type 类型
     * @return 字段列表
     */
    private static List<Field> allFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = type;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    fields.add(field);
                }
            }
            current = current.getSuperclass();
        }
        return fields;
    }

    /**
     * 驼峰字段名转下划线列名。
     *
     * @param name 字段名
     * @return 列名
     */
    private static String camelToSnake(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    /**
     * 统计正则匹配次数。
     *
     * @param text 文本
     * @param regex 正则
     * @return 次数
     */
    private static int count(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    /**
     * 读取去掉注释后的脚本正文。
     *
     * @return 脚本正文
     */
    private static String readCode() {
        return read(SCRIPT).lines()
            .filter(line -> !line.stripLeading().startsWith("--"))
            .reduce(new StringBuilder(), (sb, line) -> sb.append(line).append('\n'), StringBuilder::append)
            .toString();
    }

    /**
     * 读取文件内容。
     *
     * @param relative 相对仓库根的路径
     * @return 文件内容
     */
    private static String read(String relative) {
        Path path = repositoryRoot().resolve(relative);
        assertThat(Files.isRegularFile(path)).as("文件必须存在：%s", relative).isTrue();
        try {
            return Files.readString(path);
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
