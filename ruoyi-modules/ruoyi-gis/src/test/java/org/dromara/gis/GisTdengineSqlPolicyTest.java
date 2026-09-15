package org.dromara.gis;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tdengine.core.BaseTaosMapper;
import org.dromara.common.tdengine.core.BaseTaosModel;
import org.dromara.common.tdengine.core.BaseTaosServiceImpl;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper;
import org.dromara.gis.mybatis.GisTdengineLocalDateTimeTypeHandler;
import org.dromara.gis.service.impl.GisMonitorDataHistoryTaosService;
import org.dromara.gis.service.impl.GisTdengineMonitorDataHistoryStore;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS TDengine设计契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTdengineSqlPolicyTest {

    private static final Path REPO_ROOT = resolveRepoRoot();

    @Test
    void historyUsesCommonTaosModelMapperAndService() {
        assertThat(BaseTaosModel.class).isAssignableFrom(GisMonitorDataHistoryTaos.class);
        assertThat(BaseTaosMapper.class).isAssignableFrom(GisMonitorDataHistoryTaosMapper.class);
        assertThat(BaseTaosServiceImpl.class).isAssignableFrom(GisMonitorDataHistoryTaosService.class);
        assertThat(Files.exists(REPO_ROOT.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisTdengine" + "Properties.java")))
            .isFalse();
    }

    @Test
    void childTableNameIsStableAndDoesNotExposeRawDeviceCode() {
        String left = GisTdengineMonitorDataHistoryStore.childTable("设备/001", "FLOW");
        String right = GisTdengineMonitorDataHistoryStore.childTable("设备/001", "FLOW");
        assertThat(left).isEqualTo(right).matches("gis_mh_[0-9a-f]{24}");
        assertThat(left).doesNotContain("设备", "/");
    }

    @Test
    void storeUsesDynamicTdengineDatasourceOutsideMysqlTransaction() {
        DS dataSource = GisTdengineMonitorDataHistoryStore.class.getAnnotation(DS.class);
        Transactional transactional = GisTdengineMonitorDataHistoryStore.class.getAnnotation(Transactional.class);
        assertThat(dataSource).isNotNull();
        assertThat(dataSource.value()).isEqualTo("tdengine");
        assertThat(transactional).isNotNull();
        assertThat(transactional.propagation()).isEqualTo(Propagation.NOT_SUPPORTED);
    }

    @Test
    void historyTaosEntityDeclaresStableAndChildTableIdentity() throws Exception {
        TableName tableName = GisMonitorDataHistoryTaos.class.getAnnotation(TableName.class);
        assertThat(tableName).isNotNull();
        assertThat(tableName.value()).isEqualTo("gis.gis_monitor_history");
        assertThat(GisMonitorDataHistoryTaos.class.getDeclaredField("historyId").getAnnotation(TableId.class))
            .isNotNull();
        assertThat(GisMonitorDataHistoryTaos.class.getDeclaredField("deviceCode")).isNotNull();
        assertThat(GisMonitorDataHistoryTaos.class.getDeclaredField("metricCode")).isNotNull();
        assertThat(BaseTaosModel.class.getDeclaredField("tableName")).isNotNull();
    }

    @Test
    void storeExposesOnlyTaosEntityWriteBoundary() {
        List<String> methodNames = Arrays.stream(GisTdengineMonitorDataHistoryStore.class.getDeclaredMethods())
            .map(java.lang.reflect.Method::getName)
            .toList();
        assertThat(methodNames)
            .contains("insertBatch")
            .doesNotContain("read" + "Enabled", "write", "writeBatch", "writeTo" + "Mysql", "writeTo" + "Tdengine",
                "strict" + "Write", "writeChildTableBatch", "ensureStable");
    }

    @Test
    void historyQueriesUseMapperXmlWithoutDynamicSqlInjection() throws Exception {
        Set<String> queryMethods = Arrays.stream(GisMonitorDataHistoryTaosMapper.class.getDeclaredMethods())
            .map(java.lang.reflect.Method::getName)
            .collect(Collectors.toSet());
        assertThat(queryMethods).containsExactlyInAnyOrder(
            "selectHistory", "countHistory", "selectDeviceHistory", "countDeviceHistory", "selectBucket",
            "selectDeviceAverage", "sumMetricValue", "countExceeded", "selectDrainageRank", "selectTargetHistory");

        Path xml = REPO_ROOT.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml");
        assertThat(xml).exists();
        String content = Files.readString(xml);
        assertThat(content)
            .contains("namespace=\"org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper\"")
            .containsOnlyOnce("<resultMap id=\"historyResultMap\"")
            .contains("<resultMap id=\"averageResultMap\"")
            .containsOnlyOnce("<resultMap id=\"averageResultMap\"")
            .contains("gis.gis_monitor_history")
            .contains("id=\"selectHistory\"", "id=\"countHistory\"")
            .contains("id=\"selectDeviceHistory\"", "id=\"countDeviceHistory\"")
            .contains("id=\"selectBucket\"", "id=\"selectDeviceAverage\"")
            .contains("id=\"sumMetricValue\"", "id=\"countExceeded\"")
            .contains("id=\"selectDrainageRank\"", "id=\"selectTargetHistory\"")
            .contains("<choose>", "interval(1h)", "interval(1d)")
            .doesNotContain("${");
    }

    @Test
    void historyMapperXmlParsesAndBuildsBoundSql() throws Exception {
        Path xml = REPO_ROOT.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml");
        Configuration configuration = new Configuration();
        try (var input = Files.newInputStream(xml)) {
            new XMLMapperBuilder(input, configuration, xml.toString(), configuration.getSqlFragments()).parse();
        }

        String namespace = "org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper.";
        for (String resultMapId : List.of("historyResultMap", "averageResultMap")) {
            var collectTimeMapping = configuration.getResultMap(namespace + resultMapId).getResultMappings().stream()
                .filter(mapping -> "collectTime".equals(mapping.getProperty()))
                .findFirst()
                .orElseThrow();
            assertThat(collectTimeMapping.getTypeHandler())
                .isInstanceOf(GisTdengineLocalDateTimeTypeHandler.class);
        }

        GisMonitorDataHistoryBo query = new GisMonitorDataHistoryBo();
        query.setDeptId(30L);
        query.getParams().put("beginTime", LocalDateTime.of(2026, 8, 20, 0, 0));
        Map<String, Object> historyParams = new HashMap<>();
        historyParams.put("query", query);
        // 设备维度改为按编码集合过滤（设备类型筛选需先解析出多个设备编码），
        // 这里用两个编码同时守住 in 的多值形态。
        historyParams.put("deviceCodes", List.of("DEV-001", "DEV-002"));
        historyParams.put("offset", 20);
        historyParams.put("limit", 10);
        BoundSql historySql = configuration.getMappedStatement(namespace + "selectHistory")
            .getBoundSql(historyParams);
        assertThat(normalizeSql(historySql.getSql()))
            .contains("from gis.gis_monitor_history", "device_code in ( ? , ? )", "dept_id = ?", "collect_time >= ?")
            .endsWith("limit ? offset ?");

        Map<String, Object> averageParams = new HashMap<>();
        averageParams.put("deviceCode", "DEV-001");
        averageParams.put("metricCode", "FLOW");
        averageParams.put("type", "DAY");
        averageParams.put("beginTime", null);
        averageParams.put("endTime", null);
        BoundSql averageSql = configuration.getMappedStatement(namespace + "selectDeviceAverage")
            .getBoundSql(averageParams);
        assertThat(normalizeSql(averageSql.getSql()))
            .contains("partition by metric_code interval(1d)")
            .doesNotContain("interval(1h)");
    }

    @Test
    void everyTdengineDatePredicateUsesQuotedDateHandler() throws Exception {
        Path xml = REPO_ROOT.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml");
        String handler = "typeHandler=org.dromara.gis.mybatis.GisTdengineLocalDateTimeTypeHandler";
        List<String> datePredicates = Files.readAllLines(xml).stream()
            .filter(line -> line.contains("collect_time") && line.contains("#{"))
            .toList();

        assertThat(datePredicates).hasSize(14).allMatch(line -> line.contains(handler));
    }

    @Test
    void applicationProfilesUseTdengineWebSocketDynamicDatasource() throws Exception {
        for (String profile : List.of("application-dev.yml", "application-prod.yml")) {
            String yaml = Files.readString(REPO_ROOT.resolve("ruoyi-admin/src/main/resources").resolve(profile));
            assertThat(yaml)
                .contains("jdbc:TAOS-WS://")
                .contains("driverClassName: com.taosdata.jdbc.ws.WebSocketDriver")
                .doesNotContain("\n          url: jdbc:TAOS-RS")
                .contains("tdengine:\n          lazy: true")
                .doesNotContain("read" + "-enabled", "stable" + "-name", "gis.tdengine." + "database")
                .doesNotContain("${datasource.tdengine.")
                .doesNotContain("\ndatasource:\n  tdengine:")
                .doesNotContain("jdbc:TAOS://127.0.0.1:6030/gis");
        }
    }

    @Test
    void gisDoesNotCreateStandaloneTdengineDatasource() {
        assertThat(Files.exists(REPO_ROOT.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisTdengineConfiguration.java")))
            .isFalse();
    }

    @Test
    void migrationScriptDocumentsCompositeKeyAndRollback() throws Exception {
        String sql = Files.readString(REPO_ROOT.resolve("script/sql/update/2026-08-20-gis-monitor-history-tdengine.sql"));
        assertThat(sql).contains("history_id bigint composite key", "device_code varchar(64)",
            "新历史数据只写TDengine", "历史查询固定读取TDengine")
            .doesNotContain("write" + "-mode", "read" + "-enabled");
    }

    /** 定位仓库根目录。 */
    private static Path resolveRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("script/sql/gis.sql"))
                && Files.exists(current.resolve("ruoyi-modules/ruoyi-gis"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("无法定位仓库根目录");
    }

    /** 规整动态SQL空白字符。 */
    private static String normalizeSql(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
