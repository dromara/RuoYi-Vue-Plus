package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisControlCommandController;
import org.dromara.gis.controller.GisDashboardController;
import org.dromara.gis.controller.GisDeviceAccessConfigController;
import org.dromara.gis.controller.GisDeviceControlActionController;
import org.dromara.gis.controller.GisDeviceCollectTaskController;
import org.dromara.gis.controller.GisDeviceMetricConfigController;
import org.dromara.gis.controller.GisDeviceRawDataController;
import org.dromara.gis.controller.GisDeviceStatusController;
import org.dromara.gis.controller.GisMonitorDataController;
import org.dromara.gis.controller.GisMqttTopicRuleController;
import org.dromara.gis.controller.GisVideoChannelController;
import org.dromara.gis.controller.GisWarningRecordController;
import org.dromara.gis.controller.GisWarningRuleController;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3SqlPolicyTest {

    private static final Pattern HYPHENATED_GIS_PERMISSION_PATTERN = Pattern.compile("gis:[A-Za-z0-9]+-[A-Za-z0-9:-]+");

    private static final List<String> TABLES = List.of(
        "gis_device_access_config",
        "gis_device_metric_config",
        "gis_device_collect_task",
        "gis_device_raw_data",
        "gis_monitor_data_history",
        "gis_monitor_data_latest",
        "gis_device_status_log",
        "gis_warning_rule",
        "gis_warning_record",
        "gis_warning_process_record",
        "gis_notification_log",
        "gis_video_channel",
        "gis_control_command",
        "gis_device_control_action",
        "gis_mqtt_topic_rule"
    );

    private static final List<Class<?>> PHASE3_CONTROLLERS = List.of(
        GisDeviceAccessConfigController.class,
        GisDeviceRawDataController.class,
        GisDeviceMetricConfigController.class,
        GisDeviceCollectTaskController.class,
        GisDeviceControlActionController.class,
        GisMqttTopicRuleController.class,
        GisMonitorDataController.class,
        GisDeviceStatusController.class,
        GisWarningRuleController.class,
        GisWarningRecordController.class,
        GisVideoChannelController.class,
        GisControlCommandController.class,
        GisDashboardController.class
    );

    private static final List<String> PHASE3_DICT_TYPES = List.of(
        "gis_device_access_mode",
        "gis_device_access_protocol",
        "gis_device_auth_type",
        "gis_device_collect_mode",
        "gis_device_collect_result_status",
        "gis_metric_data_type",
        "gis_monitor_data_status",
        "gis_monitor_data_source_type",
        "gis_raw_data_parse_status",
        "gis_warning_condition_type",
        "gis_warning_level",
        "gis_warning_type",
        "gis_warning_status",
        "gis_warning_process_action",
        "gis_notification_channel",
        "gis_notification_send_status",
        "gis_video_platform_type",
        "gis_control_auth_status",
        "gis_control_execute_status"
    );

    private static final List<String> PHASE3_HTTP_ACCESS_CONFIG_CODES = List.of(
        "HTTP_GENERIC_JSON"
    );

    /**
     * 校验三期业务表结构、中文注释和关键索引。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void gisSqlDefinesAllPhase3TablesWithChineseCommentsAndNoDecimal() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        for (String table : TABLES) {
            assertThat(sql).contains("drop table if exists " + table);
            assertThat(sql).contains("create table " + table);
            assertThat(sql).containsPattern("(?s)create table " + table + ".*comment = 'GIS");
            assertThat(tableBlock(sql, table)).doesNotContain("decimal(");
        }
        assertThat(sql).doesNotContain("uk_gis_monitor_data_history_unique");
        assertThat(sql).contains("unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code)");
        assertThat(sql).contains("unique key uk_gis_device_control_action_code (action_code)");
        assertThat(sql).contains("unique key uk_gis_control_command_code (command_code)");
        assertThat(sql).contains("unique key uk_gis_control_command_device_action (device_id, action_code)");
        assertThat(sql).contains("key idx_gis_device_metric_config_scope (device_brand, device_model)");
        assertThat(sql).contains("unique key uk_gis_warning_rule_code (rule_code)");
        assertMetricScopeColumns(sql);
    }

    /**
     * 校验预警规则只保留指标编码作为规则匹配范围。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void warningRuleSqlUsesMetricOnlyScope() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String table = tableBlock(sql, "gis_warning_rule");

        assertThat(table).doesNotContain("target_type");
        assertThat(table).doesNotContain("target_id");
        assertThat(table).doesNotContain("device_type");
        assertThat(table).contains("metric_code");
        assertThat(table).contains("key idx_gis_warning_rule_metric (rule_scope, metric_code)");
    }

    /**
     * 校验预警规则支持统一规则范围和预警内容模板。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void warningRuleSqlSupportsUnifiedRuleScopeAndContentTemplate() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String ruleTable = tableBlock(sql, "gis_warning_rule");
        String recordTable = tableBlock(sql, "gis_warning_record");
        String updateSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-07-22-gis-warning-rule-unified-scope.sql"));

        assertThat(ruleTable).contains("rule_scope");
        assertThat(ruleTable).contains("content_template");
        assertThat(ruleTable).contains("key idx_gis_warning_rule_metric (rule_scope, metric_code)");
        assertThat(ruleTable).contains("key idx_gis_warning_rule_scope_condition (rule_scope, condition_type)");
        assertThat(recordTable).contains("warning_content");
        assertDictionaryInitialized(sql, "gis_warning_rule_scope");
        assertDictionaryInitialized(updateSql, "gis_warning_rule_scope");
        assertThat(sql).contains("'指标数据'", "'设备状态'");
        assertThat(updateSql).contains("'指标数据'", "'设备状态'");
    }

    /**
     * 校验三期菜单权限和系统字典。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void gisSqlDefinesPhase3MenusAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("gis:deviceAccessConfig:list");
        assertThat(sql).contains("gis:deviceRawData:list");
        assertThat(sql).contains("gis:deviceRawData:query");
        assertThat(sql).contains("gis:deviceRawData:remove");
        assertThat(sql).contains("gis:deviceMetricConfig:list");
        assertThat(sql).contains("gis:deviceCollectTask:list");
        assertThat(sql).contains("gis:monitorData:latest");
        assertThat(sql).contains("gis:monitorData:simulate");
        assertThat(sql).contains("gis:warningRule:list");
        assertThat(sql).contains("gis:warningRecord:list");
        assertThat(sql).contains("gis:videoChannel:list");
        assertThat(sql).contains("gis:videoChannel:ptz");
        assertThat(sql).contains("gis:controlCommand:list");
        assertThat(sql).contains("gis:controlCommand:send");
        assertThat(sql).contains("gis:controlCommand:auth");
        assertThat(sql).contains("gis:controlCommand:cancel");
        assertThat(sql).contains("gis:dashboard:query");
        assertThat(sql).contains("gisControl/device-control-action/index");
        assertThat(sql).contains("gis:deviceControlAction:list");
        assertThat(sql).contains("gisControl/mqtt-topic-rule/index");
        assertThat(sql).contains("gis:mqttTopicRule:list");
        assertThat(sql).contains("gis_warning_level");
        assertThat(sql).contains("gis_monitor_data_status");
        assertThat(sql).contains("gis_control_execute_status");
    }

    /** 校验远程控制指令菜单归属设备管理目录。 */
    @Test
    void controlCommandMenuBelongsToDeviceManagement() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-08-23-gis-control-command-menu.sql"));

        assertThat(gisSql).contains(
            "insert into sys_menu values(1762500000000000540, '远程控制指令', 1762500000000000300, 9,");
        assertThat(gisSql).doesNotContain(
            "insert into sys_menu values(1762500000000000540, '远程控制指令', 1762500000000000500,");
        assertThat(updateSql).contains("update sys_menu");
        assertThat(updateSql).contains("menu_id = 1762500000000000540");
        assertThat(updateSql).contains("parent_id = 1762500000000000300");
        assertThat(updateSql).contains("order_num = 9");
    }

    /** 校验设备协议配置增量脚本和菜单权限范围。 */
    @Test
    void deviceProtocolConfigIncrementalSqlIsPresentAndExcludesLegacyMappingMenu() throws Exception {
        Path update = repositoryRoot().resolve("script/sql/update/2026-08-23-gis-device-protocol-config-pages.sql");
        assertThat(Files.exists(update)).isTrue();
        String sql = Files.readString(update);
        assertThat(sql).contains("gisControl/device-control-action/index");
        assertThat(sql).contains("gis:deviceControlAction:list");
        assertThat(sql).contains("gisControl/mqtt-topic-rule/index");
        assertThat(sql).contains("gis:mqttTopicRule:list");
        assertThat(sql).contains("create table if not exists gis_device_control_action");
        assertThat(sql).contains("create table if not exists gis_mqtt_topic_rule");
        assertThat(sql).contains("insert ignore into sys_menu");
        assertThat(sql).doesNotContain("on duplicate key update");
        assertThat(sql).doesNotContain("gis:mqttCommandMapping:list");
    }

    @Test
    void controlCommandUniqueIndexIncrementalSqlIsPresent() throws Exception {
        Path update = repositoryRoot().resolve("script/sql/update/2026-08-24-gis-control-command-unique.sql");
        assertThat(Files.exists(update)).isTrue();
        String sql = Files.readString(update);
        assertThat(sql).contains(
            "validate_gis_control_code_uniqueness",
            "gis_device_control_action.action_code",
            "gis_control_command.command_code",
            "signal sqlstate '45000'",
            "uk_gis_device_control_action_code",
            "uk_gis_control_command_code");
    }

    /**
     * 校验设备SN与动作编码联合唯一索引的增量SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void controlCommandDeviceActionUniqueIncrementalSqlIsPresent() throws Exception {
        Path update = repositoryRoot().resolve(
            "script/sql/update/2026-08-25-gis-control-command-device-action-unique.sql");
        assertThat(Files.exists(update)).isTrue();
        String sql = Files.readString(update);
        assertThat(sql).contains(
            "validate_gis_control_command_device_action_uniqueness",
            "from gis_control_command",
            "action_code is not null",
            "signal sqlstate '45000'",
            "uk_gis_control_command_device_action");
    }

    /**
     * 校验上报记录开关和删除权限同步到全量及增量SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void reportLogRetentionSqlDefinesSwitchesAndRemovePermission() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-08-21-gis-report-log-retention.sql"));

        assertThat(tableBlock(gisSql, "gis_device_access_config"))
            .containsPattern("report_log_enabled\\s+char\\(1\\)\\s+not null default '0'");
        assertThat(tableBlock(gisSql, "gis_monitor_device"))
            .containsPattern("report_log_enabled\\s+char\\(1\\)\\s+not null default '0'");
        assertThat(gisSql).contains("gis:deviceRawData:remove");
        assertThat(updateSql).contains("report_log_enabled", "gis:deviceRawData:remove", "where not exists");
    }

    /**
     * 校验三期控制器权限完整同步到全量SQL和更新SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void phase3SqlScriptsDefineAllControllerPermissions() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql"))
            + Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-21-gis-report-log-retention.sql"))
            + Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-23-gis-device-protocol-config-pages.sql"))
            + Files.readString(repositoryRoot().resolve("script/sql/update/2026-09-09-gis-monitor-data-export-permission.sql"));

        for (String permission : phase3ControllerPermissions()) {
            assertThat(gisSql).contains(permission);
            assertThat(updateSql).contains(permission);
        }
    }

    /**
     * 校验GIS菜单权限码使用驼峰命名，不允许出现短横线。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void gisMenuPermissionsUseCamelCaseWithoutHyphen() throws Exception {
        List<Path> sqlFiles = List.of(
            repositoryRoot().resolve("script/sql/gis.sql"),
            repositoryRoot().resolve("script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql")
        );

        Set<String> hyphenatedPermissions = new TreeSet<>();
        for (Path sqlFile : sqlFiles) {
            Matcher matcher = HYPHENATED_GIS_PERMISSION_PATTERN.matcher(Files.readString(sqlFile));
            while (matcher.find()) {
                hyphenatedPermissions.add(matcher.group());
            }
        }

        assertThat(hyphenatedPermissions).isEmpty();
    }

    /**
     * 校验三期字典完整同步到全量SQL和更新SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void phase3SqlScriptsDefineAllDictionaries() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql"));

        for (String dictType : PHASE3_DICT_TYPES) {
            assertDictionaryInitialized(gisSql, dictType);
            assertDictionaryInitialized(updateSql, dictType);
        }
    }

    /**
     * 校验微水质仪设备类型同步到全量SQL和增量SQL，并保持增量脚本幂等。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void microWaterQualityDeviceTypeIsDefinedInAllSqlScripts() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-08-19-gis-micro-water-quality-device-type.sql"));

        assertThat(gisSql).contains("'微水质仪', 'MICRO_WATER_QUALITY', 'gis_device_type'");
        assertThat(updateSql).contains("'微水质仪', 'MICRO_WATER_QUALITY', 'gis_device_type'");
        assertThat(updateSql).contains("where dict_type = 'gis_device_type'");
        assertThat(updateSql).contains("and dict_value = 'MICRO_WATER_QUALITY'");
        assertThat(updateSql).contains("where not exists");
        assertThat(countOccurrences(updateSql, "'MICRO_WATER_QUALITY'")).isEqualTo(2);
    }

    /**
     * 校验设备类型枚举的每个取值都在全量SQL字典里有对应行。
     *
     * <p>枚举决定后端校验是否接受该值（{@code GisDeviceTypeEnum#isValid}），
     * 字典决定前端下拉能否选到、列表能否渲染出中文标签。两处缺任意一处都是
     * 「编译期无感、运行期才炸」：只有枚举没字典 → 保存报「设备类型不合法」，
     * 只有字典没枚举 → 下拉能选但保存被拒。因此用枚举反查字典做交叉校验。</p>
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void everyDeviceTypeEnumHasMatchingDictionaryEntry() throws Exception {
        // 必须先剥行注释：把字典行整行注释掉时，注释文本同样能被 contains 命中，
        // 断言会假绿（本测试的红检查实测踩到过，注释掉那一行后仍然全绿）。
        String gisSql = stripLineComments(
            Files.readString(repositoryRoot().resolve("script/sql/gis.sql")));

        for (GisDeviceTypeEnum deviceType : GisDeviceTypeEnum.values()) {
            assertThat(gisSql)
                .as("全量脚本缺少设备类型 %s（%s）的字典行", deviceType.getCode(), deviceType.getInfo())
                .contains("'" + deviceType.getInfo() + "', '" + deviceType.getCode() + "', 'gis_device_type'");
        }
    }

    /**
     * 校验企业监测设备类型同步到全量SQL和增量SQL，且增量脚本把平台接入的企业设备迁移过来。
     *
     * <p>迁移语句的判据必须是协议（{@code protocol_type = 'PMC'}）而不是设备编号清单，
     * 也不得只对 {@code WATER_QUALITY} 生效 —— 前者会在平台新增企业后漏迁移，
     * 后者语义上等价但更脆。重复执行命中 0 行由 {@code <> 'ENTERPRISE_MONITOR'} 保证。</p>
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void enterpriseMonitorDeviceTypeIsDefinedInAllSqlScripts() throws Exception {
        String baseSql = stripLineComments(
            Files.readString(repositoryRoot().resolve("script/sql/gis.sql")));
        String updateSql = stripLineComments(Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql")));

        assertThat(baseSql).contains("'企业监测设备', 'ENTERPRISE_MONITOR', 'gis_device_type'");
        assertThat(updateSql).contains("'企业监测设备', 'ENTERPRISE_MONITOR', 'gis_device_type'");
        assertThat(updateSql).contains("where dict_type = 'gis_device_type'");
        assertThat(updateSql).contains("and dict_value = 'ENTERPRISE_MONITOR'");
        assertThat(updateSql).contains("where not exists");

        // 断言前已剥掉行注释：注释里出现的字面量会让 contains/doesNotContain 假绿
        // （该陷阱此前实测踩过：注释掉的语句同样能被静态扫描命中）。
        assertThat(countOccurrences(updateSql, "update gis_monitor_device")).isEqualTo(1);
        String migration = updateSql.substring(updateSql.indexOf("update gis_monitor_device"));
        assertThat(migration)
            .as("迁移语句必须按协议判定且幂等")
            .contains("set device_type = 'ENTERPRISE_MONITOR'")
            .contains("where protocol_type = 'PMC'")
            .contains("device_type <> 'ENTERPRISE_MONITOR'")
            .doesNotContain("'WATER_QUALITY'");
    }

    /**
     * 校验指标换算表达式字段同步到全量SQL和增量SQL，并回填老FBOX配置。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void metricConvertExprIsDefinedInAllSqlScripts() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql"));

        assertThat(gisSql).contains("convert_expr     varchar(255)  null comment '指标值换算表达式(SpEL)，变量value为原始值'");
        assertThat(updateSql).contains("column_name = 'convert_expr'");
        assertThat(updateSql).contains("'value * 0.01'");
        assertThat(updateSql).contains(
            "'A_voltage'", "'B_voltage'", "'C_voltage'",
            "'A_current'", "'B_current'", "'C_current'", "'electricity'");
    }

    /**
     * 校验HTTP设备上报接入配置完整同步到全量SQL和更新SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void phase3SqlScriptsDefineHttpUploadAccessConfigs() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql"));

        for (String configCode : PHASE3_HTTP_ACCESS_CONFIG_CODES) {
            assertAccessConfigInitialized(gisSql, configCode);
            assertAccessConfigInitialized(updateSql, configCode);
        }
        assertThat(gisSql).doesNotContain("SCJ_RTU01_HTTP");
        assertThat(updateSql).doesNotContain("SCJ_RTU01_HTTP");
    }

    /**
     * 校验HJ212字典和TCP接入配置同步到全量SQL与独立增量SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void hj212SqlScriptsDefineDictionariesAndTcpAccessConfig() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(
            repositoryRoot().resolve("script/sql/update/2026-08-17-gis-hj212-2017-tcp-access.sql"));

        assertHj212AccessConfigInitialized(gisSql);
        assertHj212AccessConfigInitialized(updateSql);
    }

    /**
     * 校验SL651字典和TCP接入配置同步到全量SQL与独立增量SQL。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void sl651SqlScriptsDefineDictionariesAndTcpAccessConfig() throws Exception {
        String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(
            repositoryRoot().resolve("script/sql/update/2026-12-01-gis-sl651-2014-tcp-access.sql"));

        assertSl651AccessConfigInitialized(gisSql);
        assertSl651AccessConfigInitialized(updateSql);
    }

    /**
     * 查找仓库根目录。
     *
     * @return 仓库根目录
     */
    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }

    /**
     * 截取指定三期表的建表SQL块。
     *
     * @param sql 完整SQL
     * @param table 表名
     * @return 建表SQL块
     */
    private String tableBlock(String sql, String table) {
        int start = sql.indexOf("create table " + table);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = sql.indexOf(";\n\n-- ----------------------------", start);
        assertThat(end).isGreaterThan(start);
        return sql.substring(start, end);
    }

    /**
     * 读取三期控制器声明的权限集合。
     *
     * @return 权限集合
     */
    private Set<String> phase3ControllerPermissions() {
        Set<String> permissions = new TreeSet<>();
        for (Class<?> controller : PHASE3_CONTROLLERS) {
            for (Method method : controller.getDeclaredMethods()) {
                SaCheckPermission permission = method.getAnnotation(SaCheckPermission.class);
                if (permission != null) {
                    permissions.addAll(Arrays.asList(permission.value()));
                }
            }
        }
        return permissions;
    }

    /**
     * 校验字典类型和字典值都存在初始化语句。
     *
     * @param sql SQL文本
     * @param dictType 字典类型
     */
    private void assertDictionaryInitialized(String sql, String dictType) {
        assertThat(sql).containsPattern("insert into sys_dict_type values\\([^;]*'" + dictType + "'");
        assertThat(sql).containsPattern("insert into sys_dict_data values\\([^;]*'" + dictType + "'");
    }

    /**
     * 校验接入配置存在初始化语句并指向统一HTTP上报入口。
     *
     * @param sql SQL文本
     * @param configCode 配置编号
     */
    private void assertAccessConfigInitialized(String sql, String configCode) {
        assertThat(sql).containsPattern("insert into gis_device_access_config values\\([^;]*'" + configCode + "'");
        assertThat(sql).containsPattern("insert into gis_device_access_config values\\([^;]*'" + configCode + "'[^;]*'DIRECT'[^;]*'HTTP'[^;]*'/data/upload'");
    }

    /**
     * 校验HJ212字典值和TCP接入配置已初始化。
     *
     * @param sql SQL文本
     */
    private void assertHj212AccessConfigInitialized(String sql) {
        assertThat(sql).contains("'HJ212', 'gis_device_protocol_type'");
        assertThat(sql).contains("'HJ212', 'gis_device_access_protocol'");
        assertThat(sql).contains("'HJ212', 'gis_monitor_data_source_type'");
        assertThat(sql).contains("'PASSWORD', 'gis_device_auth_type'");
        assertThat(sql).containsPattern(
            "insert into gis_device_access_config values\\([^;]*'HJ212_2017_TCP'[^;]*'DIRECT'[^;]*'HJ212'[^;]*'tcp://0.0.0.0:9021'");
    }

    /**
     * 校验SL651字典值和TCP接入配置已初始化。
     *
     * @param sql SQL文本
     */
    private void assertSl651AccessConfigInitialized(String sql) {
        assertThat(sql).contains("'SL651', 'gis_device_protocol_type'");
        assertThat(sql).contains("'SL651', 'gis_device_access_protocol'");
        assertThat(sql).contains("'SL651', 'gis_monitor_data_source_type'");
        assertThat(sql).contains("'RM-LS', 'RM-LS', 'gis_device_brand'");
        assertThat(sql).contains("'RM-LS-400XC', 'RM-LS-400XC', 'gis_device_model'");
        assertThat(sql).containsPattern(
            "insert into gis_device_access_config values\\([^;]*'SL651_2014_TCP'[^;]*'DIRECT'[^;]*'SL651'[^;]*'tcp://0.0.0.0:9022'");
    }

    /**
     * 统计文本中指定片段出现次数。
     *
     * @param text 原文本
     * @param fragment 目标片段
     * @return 出现次数
     */
    private int countOccurrences(String text, String fragment) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(fragment, index)) >= 0) {
            count++;
            index += fragment.length();
        }
        return count;
    }

    /**
     * 剥掉 SQL 的行注释（{@code --} 起至行尾），只保留可执行语句文本。
     *
     * <p>静态扫描 SQL 断言前必须调用本方法：注释里出现的字面量同样能被
     * {@code contains} / {@code doesNotContain} 命中，会让断言假绿
     * （实测踩过：把字典行整行注释掉后断言仍然通过）。</p>
     *
     * @param sql 原始SQL
     * @return 去掉行注释后的SQL
     */
    private String stripLineComments(String sql) {
        return sql.lines()
            .map(line -> {
                int index = line.indexOf("--");
                return index >= 0 ? line.substring(0, index) : line;
            })
            .collect(Collectors.joining("\n"));
    }

    /**
     * 校验指标配置支持品牌型号作用域。
     *
     * @param sql SQL文本
     */
    private void assertMetricScopeColumns(String sql) {
        String block = tableBlock(sql, "gis_device_metric_config");
        assertThat(block).doesNotContain("device_id");
        assertThat(block).doesNotContain("access_config_id");
        assertThat(block).doesNotContain("device_type");
        assertThat(block).contains("device_brand     varchar(64)  not null comment '设备品牌'");
        assertThat(block).contains("device_model     varchar(64)  not null comment '设备型号'");
        assertThat(block).contains("history_enabled  char(1)      not null default '0' comment '是否记录历史数据，0是，1否'");
        assertThat(block).contains("unique key uk_gis_device_metric_config_brand_model_metric (device_brand, device_model, metric_code)");
    }
}
