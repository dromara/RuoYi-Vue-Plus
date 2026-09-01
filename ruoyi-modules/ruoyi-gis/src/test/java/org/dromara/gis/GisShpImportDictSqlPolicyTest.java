package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * SHP 导入补字典 SQL 策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisShpImportDictSqlPolicyTest {

    @Test
    void shpImportDictSqlInitializesNewNodeTypesAndMaterials() throws IOException {
        var sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-31-gis-shp-import-dict.sql"));

        assertThat(sql).contains("'GIS节点类型', 'gis_pipeline_node_type'");
        for (String value : List.of("CELLAR_WELL", "SEPTIC_TANK", "RESERVED_OUTLET", "HOUSEHOLD_OUTLET",
            "PUMP_STATION", "OUTLET", "INLET", "BLIND_WELL", "DISCHARGE_OUTLET", "MAINTENANCE_WELL", "RISER")) {
            assertThat(sql).contains("'" + value + "'");
        }

        assertThat(sql).contains("'GIS管材', 'gis_pipeline_material'");
        for (String value : List.of("铸铁", "铁", "拖拉管", "方渠", "渠", "空管")) {
            assertThat(sql).contains("'" + value + "', '" + value + "', 'gis_pipeline_material'");
        }
    }

    @Test
    void layerDataTypeDictIsInitializedInFullAndUpdateSql() throws IOException {
        var fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        var updateSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-09-01-gis-layer-data-type.sql"));

        // 全量脚本与增量脚本都初始化 gis_layer_data_type 字典（point/pipeline/river）
        for (String sql : List.of(fullSql, updateSql)) {
            assertThat(sql).contains("'GIS图层数据类型', 'gis_layer_data_type'");
            assertThat(sql).contains("'管点', 'point', 'gis_layer_data_type'");
            assertThat(sql).contains("'管网', 'pipeline', 'gis_layer_data_type'");
            assertThat(sql).contains("'河道', 'river', 'gis_layer_data_type'");
        }
        // 全量 DDL 含 data_type 列，增量脚本含 ALTER 语句与存量回填
        assertThat(fullSql).contains("`data_type` varchar(16)");
        assertThat(updateSql).contains("alter table gis_layer add column data_type");
        assertThat(updateSql).contains("update gis_layer set data_type = 'pipeline'");
    }

    @Test
    void layerGeometryTypeDictIsInitializedInFullAndUpdateSql() throws IOException {
        var fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        var updateSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-09-01-gis-layer-geometry-type-dict.sql"));

        for (String sql : List.of(fullSql, updateSql)) {
            assertThat(sql).contains("'GIS图层几何类型', 'gis_layer_geometry_type'");
            assertThat(sql).contains("'点', 'POINT', 'gis_layer_geometry_type'");
            assertThat(sql).contains("'线', 'LINESTRING', 'gis_layer_geometry_type'");
            assertThat(sql).contains("'面', 'POLYGON', 'gis_layer_geometry_type'");
        }
    }

    @Test
    void layerGeometryTypeEnumMatchesDictValues() {
        // 枚举口径必须与字典/数据库列一致：线是 LINESTRING（不是 LINE）
        assertThat(org.dromara.gis.enums.GisLayerGeometryTypeEnum.isValid("LINESTRING")).isTrue();
        assertThat(org.dromara.gis.enums.GisLayerGeometryTypeEnum.isValid("POINT")).isTrue();
        assertThat(org.dromara.gis.enums.GisLayerGeometryTypeEnum.isValid("POLYGON")).isTrue();
        assertThat(org.dromara.gis.enums.GisLayerGeometryTypeEnum.isValid("LINE")).isFalse();
    }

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
}
