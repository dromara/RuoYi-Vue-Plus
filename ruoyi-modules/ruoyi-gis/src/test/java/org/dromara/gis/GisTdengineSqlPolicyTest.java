package org.dromara.gis;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.common.tdengine.core.BaseTaosMapper;
import org.dromara.common.tdengine.core.BaseTaosModel;
import org.dromara.common.tdengine.core.BaseTaosServiceImpl;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper;
import org.dromara.gis.service.impl.GisMonitorDataHistoryTaosService;
import org.dromara.gis.service.impl.GisTdengineMonitorDataHistoryStore;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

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
    void applicationProfilesUseTdengineRestDynamicDatasource() throws Exception {
        for (String profile : List.of("application-dev.yml", "application-prod.yml")) {
            String yaml = Files.readString(REPO_ROOT.resolve("ruoyi-admin/src/main/resources").resolve(profile));
            assertThat(yaml)
                .contains("jdbc:TAOS-RS://")
                .contains("driverClassName: com.taosdata.jdbc.rs.RestfulDriver")
                .contains("tdengine:\n          lazy: true")
                .contains("url: jdbc:TAOS-RS://127.0.0.1:6041/gis")
                .contains("username: root")
                .contains("password: taosdata")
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
}
