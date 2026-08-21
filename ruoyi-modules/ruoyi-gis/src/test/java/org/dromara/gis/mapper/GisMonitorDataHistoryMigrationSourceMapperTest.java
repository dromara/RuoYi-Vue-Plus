package org.dromara.gis.mapper;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.param.GisMonitorDataHistoryMigrationRow;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationSnapshot;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS历史监测数据迁移源查询Mapper测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDataHistoryMigrationSourceMapperTest {

    private static final Path REPOSITORY_ROOT = repositoryRoot();
    private static final Path MAPPER_XML = REPOSITORY_ROOT.resolve(
        "ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryMigrationSourceMapper.xml");

    @Test
    void mapperExposesSnapshotAndCursorQueries() {
        assertThat(GisMonitorDataHistoryMigrationSourceMapper.class.getDeclaredMethods())
            .extracting(java.lang.reflect.Method::getName)
            .containsExactlyInAnyOrder("selectSourceSnapshot", "selectAfterHistoryId");
        assertThat(GisMonitorHistoryMigrationSnapshot.class).isNotNull();
        assertThat(GisMonitorDataHistoryMigrationRow.class).isNotNull();
    }

    @Test
    void mapperXmlUsesBoundCursorAndDeviceJoin() throws Exception {
        String xml = Files.readString(MAPPER_XML);

        assertThat(xml)
            .contains("namespace=\"org.dromara.gis.mapper.GisMonitorDataHistoryMigrationSourceMapper\"")
            .contains("gis_monitor_data_history")
            .contains("gis_monitor_device")
            .contains("del_flag = '0'")
            .contains("history_id &gt; #{lastHistoryId}")
            .contains("history_id &lt;= #{sourceMaxHistoryId}")
            .contains("order by h.history_id asc")
            .contains("limit #{limit}")
            .contains("invalid_device_code_count")
            .doesNotContain("${");
    }

    @Test
    void mapperXmlParsesAndBuildsSnapshotAndCursorSql() throws Exception {
        Configuration configuration = new Configuration();
        try (var input = Files.newInputStream(MAPPER_XML)) {
            new XMLMapperBuilder(input, configuration, MAPPER_XML.toString(),
                configuration.getSqlFragments()).parse();
        }

        String namespace = "org.dromara.gis.mapper.GisMonitorDataHistoryMigrationSourceMapper.";
        BoundSql snapshotSql = configuration.getMappedStatement(namespace + "selectSourceSnapshot")
            .getBoundSql(null);
        assertThat(normalizeSql(snapshotSql.getSql()))
            .contains("count(*) as source_total")
            .contains("coalesce(max(h.history_id), 0) as source_max_history_id")
            .contains("min(h.collect_time) as min_collect_time")
            .contains("max(h.collect_time) as max_collect_time")
            .contains("h.del_flag = '0'");

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("lastHistoryId", 100L);
        parameters.put("sourceMaxHistoryId", 1000L);
        parameters.put("limit", 5000);
        BoundSql cursorSql = configuration.getMappedStatement(namespace + "selectAfterHistoryId")
            .getBoundSql(parameters);
        assertThat(normalizeSql(cursorSql.getSql()))
            .contains("h.history_id > ?")
            .contains("h.history_id <= ?")
            .contains("h.del_flag = '0'")
            .endsWith("order by h.history_id asc limit ?");
        assertThat(cursorSql.getParameterMappings())
            .extracting(mapping -> mapping.getProperty())
            .containsExactly("lastHistoryId", "sourceMaxHistoryId", "limit");
    }

    @Test
    void migrationRowConvertsAllTdengineFieldsToHistoryEntity() {
        LocalDateTime collectTime = LocalDateTime.of(2026, 8, 21, 10, 30);
        GisMonitorDataHistoryMigrationRow row = new GisMonitorDataHistoryMigrationRow();
        row.setHistoryId(101L);
        row.setDeviceId(11L);
        row.setDeviceCode("DEV-001");
        row.setDeptId(21L);
        row.setEnterpriseId(31L);
        row.setTargetType("OUTFALL");
        row.setTargetId(41L);
        row.setMetricCode("FLOW");
        row.setMetricName("流量");
        row.setMetricValue("12.5");
        row.setMetricUnit("m3/h");
        row.setCollectTime(collectTime);
        row.setDataStatus("NORMAL");
        row.setSourceType("MQTT");
        row.setRawDataId(51L);
        row.setRemark("历史回填");

        GisMonitorDataHistory history = row.toHistory();

        assertThat(row.getDeviceCode()).isEqualTo("DEV-001");
        assertThat(history.getHistoryId()).isEqualTo(101L);
        assertThat(history.getDeviceId()).isEqualTo(11L);
        assertThat(history.getDeptId()).isEqualTo(21L);
        assertThat(history.getEnterpriseId()).isEqualTo(31L);
        assertThat(history.getTargetType()).isEqualTo("OUTFALL");
        assertThat(history.getTargetId()).isEqualTo(41L);
        assertThat(history.getMetricCode()).isEqualTo("FLOW");
        assertThat(history.getMetricName()).isEqualTo("流量");
        assertThat(history.getMetricValue()).isEqualTo("12.5");
        assertThat(history.getMetricUnit()).isEqualTo("m3/h");
        assertThat(history.getCollectTime()).isEqualTo(collectTime);
        assertThat(history.getDataStatus()).isEqualTo("NORMAL");
        assertThat(history.getSourceType()).isEqualTo("MQTT");
        assertThat(history.getRawDataId()).isEqualTo(51L);
        assertThat(history.getRemark()).isEqualTo("历史回填");
    }

    /** 定位仓库根目录。 */
    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }

    /** 规整SQL空白字符。 */
    private static String normalizeSql(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
