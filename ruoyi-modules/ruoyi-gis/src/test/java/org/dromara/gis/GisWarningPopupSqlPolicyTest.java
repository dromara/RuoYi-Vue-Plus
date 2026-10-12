package org.dromara.gis;

import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.enums.GisWarningPointStatusEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 报警提示窗 SQL 增量脚本的策略测试。
 *
 * <p>守住三件事：脚本幂等且不破坏既有表、实体字段与建表列一一对应、
 * 新增枚举取值都有字典条目，并核对 {@code gis.sql} 与增量脚本同步。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningPopupSqlPolicyTest {

    /** 增量脚本相对仓库根的路径。 */
    private static final String SCRIPT = "script/sql/update/2026-10-10-gis-warning-popup-window.sql";

    /** 全量脚本相对仓库根的路径。 */
    private static final String FULL = "script/sql/gis.sql";

    /**
     * 每条 insert 都必须带判重，禁止删了重插。
     */
    @Test
    void everyInsertIsIdempotentAndNonDestructive() {
        String sql = readCode(SCRIPT);

        int inserts = count(sql, "(?i)insert into ");
        int guarded = count(sql, "(?i)not exists") - count(sql, "(?i)create table if not exists");
        assertThat(inserts).as("应写入 2 条字典类型 + 11 条字典取值 + 3 条菜单").isEqualTo(16);
        assertThat(guarded).as("每条 insert 都必须带 not exists 判重").isEqualTo(inserts);
        assertThat(sql).as("不得出现任何 delete").doesNotContainIgnoringCase("delete from");
        assertThat(sql)
            .as("不得出现 drop table / truncate，重跑不能毁数据")
            .doesNotContainIgnoringCase("drop table")
            .doesNotContainIgnoringCase("truncate ");
    }

    /**
     * 建表语句可重复执行。
     */
    @Test
    void newTableUsesCreateIfNotExists() {
        String sql = readCode(SCRIPT);

        assertThat(sql).contains("create table if not exists gis_warning_popup");
        assertThat(sql).contains("create table if not exists gis_warning_popup_record");
        assertThat(count(sql, "(?i)create table ")).isEqualTo(2);
    }

    /**
     * 电导率三级超标改为定值 1000。
     */
    @Test
    void conductivitySevereRuleIsChangedToFixedValue() {
        String sql = readCode(SCRIPT);

        assertThat(sql)
            .as("必须把电导率三级规则改为定值 1000")
            .contains("wq_conductivity_severe_exceed")
            .contains("threshold_value      = 1000")
            .contains("threshold_multiplier = null");
    }

    /**
     * 新增的每个字典枚举取值都必须在脚本里有字典条目。
     */
    @Test
    void everyEnumValueHasADictionaryEntry() {
        String sql = readCode(SCRIPT);

        for (GisWarningPopupStatusEnum item : GisWarningPopupStatusEnum.values()) {
            assertThat(sql)
                .as("字典 gis_warning_popup_status 缺少取值 %s", item.getCode())
                .contains("'" + item.getCode() + "', 'gis_warning_popup_status'");
        }
        for (GisWarningPointStatusEnum item : GisWarningPointStatusEnum.values()) {
            assertThat(sql)
                .as("字典 gis_warning_point_status 缺少取值 %s", item.getCode())
                .contains("'" + item.getCode() + "', 'gis_warning_point_status'");
        }
    }

    /**
     * 提示窗表的后续新增列必须守卫式补列，不能只依赖 create table if not exists。
     *
     * <p>「提示窗表已由早前版本建立」的库里，{@code create table if not exists} 会整句跳过，
     * 后加的列永远补不上，运行期直接报 Unknown column。这类问题只在已升级的存量环境暴露，
     * 全新安装一切正常，因此必须用测试钉住。</p>
     */
    @Test
    void laterPopupColumnsAreAddedGuardedForExistingTables() {
        String script = readCode(SCRIPT);

        for (String column : List.of("trigger_warning_id", "latest_warning_id")) {
            assertThat(script)
                .as("提示窗表后续新增列 %s 必须守卫式补列", column)
                .contains("'alter table gis_warning_popup add column " + column + " ");
        }
        assertThat(script)
            .as("补列前必须查 information_schema.columns")
            .contains("table_name = 'gis_warning_popup'")
            .contains("column_name = 'trigger_warning_id'")
            .contains("column_name = 'latest_warning_id'");
        assertThat(script)
            .as("新增列上的索引同样要守卫式补建")
            .contains("'alter table gis_warning_popup add key idx_gis_warning_popup_trigger_warning");
    }

    /**
     * 用中间表承载「提示窗本轮触发过哪些预警记录」，而不是给预警记录表加反向链接列。
     */
    @Test
    void popupRecordLinkIsAMiddleTable() {
        String script = readCode(SCRIPT);
        String full = readCode(FULL);

        for (String text : List.of(script, full)) {
            assertThat(text)
                .as("关联必须落在独立的中间表上")
                .contains("gis_warning_popup_record")
                .contains("unique key uk_gis_warning_popup_record (popup_id, warning_id)")
                .contains("key idx_gis_warning_popup_record_warning (warning_id)");
        }
        assertThat(script)
            .as("关联类型列用于区分触发/升级/刷新")
            .contains("link_type");
        assertThat(script)
            .as("不得在既有预警记录表上加 popup_id 反向链接列")
            .doesNotContain("add column popup_id");
        assertThat(script)
            .as("早期中间版本已落库的反向链接列应被守卫式清理")
            .contains("drop column popup_id")
            .contains("drop index idx_gis_warning_record_popup");
        assertThat(full)
            .as("gis_warning_record 建表不得带 popup_id 列")
            .doesNotContain("key idx_gis_warning_record_popup");
    }

    /**
     * 「提示窗列表」必须是监测预警菜单组下的独立页面菜单，且与前端组件路径一致。
     */
    @Test
    void popupListMenuPageIsDeclared() {
        String script = readCode(SCRIPT);
        String full = readCode(FULL);

        for (String text : List.of(script, full)) {
            assertThat(text)
                .as("提示窗列表页面菜单缺失或组件路径不对")
                .contains("1762500000000000560")
                .contains("'提示窗列表'")
                .contains("gisControl/warning-popup/index");
        }
        assertThat(script)
            .as("页面菜单的权限码应为 list，并紧跟预警记录排在 order_num=3")
            .contains("'gis:warningPopup:list', 'mdi:bell-alert'");
    }

    /**
     * 建表列必须覆盖实体声明与 {@code BaseEntity} 的全部字段。
     */
    @Test
    void tableColumnsCoverEntityFields() {
        String sql = readCode(SCRIPT);

        assertThat(missingColumns(sql, GisWarningPopup.class))
            .as("gis_warning_popup 的建表列应覆盖实体全部字段")
            .isEmpty();
    }

    /**
     * 权限码必须与控制器一致，且全量脚本与增量脚本同步。
     */
    @Test
    void permissionCodesMatchControllerAndFullScript() {
        String sql = readCode(SCRIPT);
        String full = readCode(FULL);

        for (String perm : List.of("gis:warningPopup:list", "gis:warningPopup:query", "gis:warningPopup:confirm")) {
            assertThat(sql).as("增量脚本缺少权限 %s", perm).contains("'" + perm + "'");
            assertThat(full).as("gis.sql 缺少权限 %s", perm).contains("'" + perm + "'");
        }
    }

    /**
     * 全量脚本必须同步建表、字典与权限。
     */
    @Test
    void fullScriptCarriesTableDictAndPermissions() {
        String full = readCode(FULL);

        assertThat(full).contains("create table gis_warning_popup");
        assertThat(full).contains("'gis_warning_popup_status'");
        assertThat(full).contains("'gis_warning_point_status'");
        assertThat(full).contains("'gis:warningPopup:list'");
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
     * 取实体字段对应的列名（驼峰转下划线）。
     *
     * @param entityType 实体类型
     * @return 列名列表
     */
    private static List<String> declaredColumns(Class<?> entityType) {
        List<String> columns = new ArrayList<>();
        Class<?> current = entityType;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isSynthetic() || java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                columns.add(columnName(field.getName()));
            }
            current = current.getSuperclass();
        }
        return columns;
    }

    /**
     * 驼峰转下划线。
     *
     * @param name 字段名
     * @return 列名
     */
    private static String columnName(String name) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                builder.append('_').append(Character.toLowerCase(c));
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    /**
     * 读取脚本并剥掉注释。
     *
     * @param path 仓库内相对路径
     * @return 去注释正文
     */
    private static String readCode(String path) {
        String sql = read(path);
        return sql.replaceAll("(?m)--.*$", "").replaceAll("(?s)/\\*.*?\\*/", "");
    }

    /**
     * 读取脚本。
     *
     * @param path 仓库内相对路径
     * @return 脚本正文
     */
    private static String read(String path) {
        try {
            return Files.readString(repositoryRoot().resolve(path));
        } catch (IOException e) {
            throw new IllegalStateException("读取脚本失败：" + path, e);
        }
    }

    /**
     * 统计匹配次数。
     *
     * @param text 文本
     * @param regex 正则
     * @return 次数
     */
    private static int count(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        int total = 0;
        while (matcher.find()) {
            total++;
        }
        return total;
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
