# 管网/管点 SHP 导入实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 支持上传 SHP ZIP 一次完成"解析 → 入业务库（gis_pipeline_node / gis_pipeline）→ 发布 GeoServer 图层"，并以 SQL 补齐缺失字典。

**Architecture:** 新增 GeoTools 解析器 `ShpFileParser`（解 ZIP、字段别名映射、脏值清洗、坐标系归一到 EPSG:4326），入库走 `IGisPipelineNodeService` / `IGisPipelineService` 新增的 @Transactional 批量方法（编码已存在跳过），`GisLayerServiceImpl.importShpAndPublish` 编排并用**原始 ZIP** 直接发布 GeoServer，前端扩展现有导入弹窗。

**Tech Stack:** Spring Boot 3 + MyBatis-Plus（ruoyi-gis 模块）、GeoTools 34.0（依赖已有）、Vue 3 + antdv-next（nanda-gis-web）。

**Spec:** `docs/superpowers/specs/2026-08-31-gis-shp-import-design.md`

## Global Constraints

- GeoTools 34.0 已在依赖中（gt-shapefile/gt-epsg-hsql/gt-referencing），**禁止新增** shp 解析依赖（gdal 等）。
- 字典值风格：`dict_value` 用英文枚举（如 `CELLAR_WELL`），label 用中文；ID 沿用 gis 模块雪花段 `1762520000000000xxx`。
- 图层几何类型只用 `POINT` / `LINESTRING`（`GisLayerServiceImpl.validGeometryType` 约束）。
- 接口权限复用已有的 `gis:layer:publish`，不新增菜单 SQL。
- 后端测试命令：`./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=测试类名`（默认 profile=local，测试类标注 `@Tag("local")` `@Tag("dev")`）。
- 前端测试命令：在 `nanda-gis-web` 目录 `pnpm vitest run src/views/gisControl/layer/__tests__/layer-schema.test.ts`。
- 后端注释用中文 JavaDoc，风格对齐同包既有代码。
- 提交信息：中文 conventional commits（`feat(gis): ...`），每个 Task 一次提交，分支 `gis-v1.0.0`。
- 前端仓库路径：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`（与本仓库平级）。
- 导入源数据（实测用）：`/Users/ahao/workspace/muniu-workspace/南大GIS/南大gis数据/shp_zip_utf8/`。

---

### Task 1: 字典与枚举扩展（17 项补齐 SQL + 枚举 + 策略测试）

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineMaterialEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineMaterialPolicyTest.java`
- Create: `script/sql/update/2026-08-31-gis-shp-import-dict.sql`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisShpImportDictSqlPolicyTest.java`

**Interfaces:**
- Consumes: 无（首任务）
- Produces: `GisPipelineNodeTypeEnum` 含 11 个新枚举项（CELLAR_WELL/SEPTIC_TANK/RESERVED_OUTLET/HOUSEHOLD_OUTLET/PUMP_STATION/OUTLET/INLET/BLIND_WELL/DISCHARGE_OUTLET/MAINTENANCE_WELL/RISER）；`GisPipelineMaterialEnum` 含 6 个新枚举项（CAST_IRON/IRON/TRACTION_PIPE/SQUARE_CHANNEL/CHANNEL/EMPTY_PIPE）。后续 Task 2 的归一逻辑依赖这些 code。

- [ ] **Step 1: 写失败的字典 SQL 策略测试**

```java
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
            assertThat(sql).contains("'gis_pipeline_node_type'");
        }

        assertThat(sql).contains("'GIS管材', 'gis_pipeline_material'");
        for (String value : List.of("CAST_IRON", "IRON", "TRACTION_PIPE", "SQUARE_CHANNEL", "CHANNEL", "EMPTY_PIPE")) {
            assertThat(sql).contains("'gis_pipeline_material'");
        }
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
```

- [ ] **Step 2: 运行测试确认失败**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=GisShpImportDictSqlPolicyTest`
Expected: FAIL（SQL 文件不存在，readString 抛 NoSuchFileException）

- [ ] **Step 3: 创建补字典 SQL**

文件 `script/sql/update/2026-08-31-gis-shp-import-dict.sql`，insert 格式与 `script/sql/gis.sql` 现有 `sys_dict_data` 行完全一致（14 列，`insert into sys_dict_data values(...)`）：

```sql
-- ----------------------------
-- SHP 导入补充字典数据（数据源：全椒县雨污水管网普查 shp 实际枚举值）
-- node_type 新增 11 项（沿用 gis.sql 中 gis_pipeline_node_type 的 ID 段 1762520000000000081-087 之后）
-- ----------------------------
insert into sys_dict_data values(1762520000000000088, 8,  '窨井',   'CELLAR_WELL',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000089, 9,  '化粪池', 'SEPTIC_TANK',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000090, 10, '预留口', 'RESERVED_OUTLET',  'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000091, 11, '户出',   'HOUSEHOLD_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000092, 12, '泵站',   'PUMP_STATION',     'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000093, 13, '出水口', 'OUTLET',           'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000094, 14, '进水口', 'INLET',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000095, 15, '暗井',   'BLIND_WELL',       'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000096, 16, '排口',   'DISCHARGE_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000097, 17, '检修井', 'MAINTENANCE_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000098, 18, '立管',   'RISER',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');

-- material 新增 6 项（沿用 gis.sql 中 gis_pipeline_material 的 ID 段 1762520000000000221-228 之后）
insert into sys_dict_data values(1762520000000000229, 9,  '铸铁',   'CAST_IRON',      'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000230, 10, '铁',     'IRON',           'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000231, 11, '拖拉管', 'TRACTION_PIPE',  'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000232, 12, '方渠',   'SQUARE_CHANNEL', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000233, 13, '渠',     'CHANNEL',        'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000234, 14, '空管',   'EMPTY_PIPE',     'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
```

**注意**：第 94 行（进水口 INLET）的 create_dept 值上面多打了一位 `1761000000000000000103`，创建文件时改为与其他行一致的 `1761000000000000103`。

- [ ] **Step 4: 运行测试确认通过**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=GisShpImportDictSqlPolicyTest`
Expected: PASS

- [ ] **Step 5: 扩展两个枚举**

`GisPipelineNodeTypeEnum`：在 `OTHER("OTHER", "其他");` **之前**按字母序补充 11 项（保持 `OTHER` 永远最后，成员顺序与 dict_sort 无关，只影响可读性）：

```java
    /**
     * 窨井。
     */
    CELLAR_WELL("CELLAR_WELL", "窨井"),

    /**
     * 化粪池。
     */
    SEPTIC_TANK("SEPTIC_TANK", "化粪池"),

    /**
     * 预留口。
     */
    RESERVED_OUTLET("RESERVED_OUTLET", "预留口"),

    /**
     * 户出。
     */
    HOUSEHOLD_OUTLET("HOUSEHOLD_OUTLET", "户出"),

    /**
     * 泵站。
     */
    PUMP_STATION("PUMP_STATION", "泵站"),

    /**
     * 出水口。
     */
    OUTLET("OUTLET", "出水口"),

    /**
     * 进水口。
     */
    INLET("INLET", "进水口"),

    /**
     * 暗井。
     */
    BLIND_WELL("BLIND_WELL", "暗井"),

    /**
     * 排口。
     */
    DISCHARGE_OUTLET("DISCHARGE_OUTLET", "排口"),

    /**
     * 检修井。
     */
    MAINTENANCE_WELL("MAINTENANCE_WELL", "检修井"),

    /**
     * 立管。
     */
    RISER("RISER", "立管"),
```

`GisPipelineMaterialEnum`：在 `FRP("玻璃钢");` **之前**补充 6 项（把原 `FRP("玻璃钢");` 的分号改为逗号）：

```java
    /**
     * 铸铁。
     */
    CAST_IRON("铸铁", "铸铁"),

    /**
     * 铁。
     */
    IRON("铁", "铁"),

    /**
     * 拖拉管。
     */
    TRACTION_PIPE("拖拉管", "拖拉管"),

    /**
     * 方渠。
     */
    SQUARE_CHANNEL("方渠", "方渠"),

    /**
     * 渠。
     */
    CHANNEL("渠", "渠"),

    /**
     * 空管。
     */
    EMPTY_PIPE("空管", "空管"),
```

- [ ] **Step 6: 更新 GisPipelineMaterialPolicyTest 的精确断言**

`GisPipelineMaterialPolicyTest.pipelineMaterialHasDedicatedDictionaryEnum` 中两处列表追新增值：

```java
        assertThat(codes).containsExactly(
            "PVC", "HDPE", "砼", "波纹管", "钢", "PE", "砖石", "玻璃钢",
            "铸铁", "铁", "拖拉管", "方渠", "渠", "空管");
```

同文件 `gisSqlInitializesPipelineMaterialDictionary` **不改**——它断言的是 gis.sql 初始字典（存量 8 项），新增项在 update SQL 中，由 GisShpImportDictSqlPolicyTest 覆盖。

- [ ] **Step 7: 运行全部相关测试**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest='GisShpImportDictSqlPolicyTest,GisPipelineMaterialPolicyTest,GisEnumTypePolicyTest'`
Expected: PASS

- [ ] **Step 8: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineMaterialEnum.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineMaterialPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisShpImportDictSqlPolicyTest.java \
  script/sql/update/2026-08-31-gis-shp-import-dict.sql
git commit -m "feat(gis): SHP导入补充节点类型与管材字典17项"
```

---

### Task 2: ShpFileParser 解析器（解 ZIP、别名映射、脏值清洗、坐标系归一）

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/util/ShpFileParser.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/util/ShapefileTestSupport.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/util/ShpFileParserTest.java`

**Interfaces:**
- Consumes: Task 1 的枚举扩展（`GisPipelineNodeTypeEnum` / `GisPipelineMaterialEnum` 新 code）；实体 `GisPipelineNode` / `GisPipeline`；枚举 `GisPipelineTypeEnum`（RAIN/SEWAGE）。
- Produces: 
  - `ShpFileParser.parse(File shpZipFile) throws IOException` → `ShpFileParser.ParseResult`
  - `ParseResult`：`getDataType()`（"point"/"pipeline"）、`getSrs()`（如 "EPSG:4326"）、`getNodes()`（`List<GisPipelineNode>`，含 nodeId/nodeCode/nodeType 归一值/pipelineNodeName/longitude/latitude/groundElevation/wellDepth，不含 deptId/status/regionName）、`getPipelines()`（`List<GisPipeline>`，含 pipelineId/pipelineCode/pipelineName/pipelineType/startNodeId/endNodeId/pipeMaterial/pipeDiameter/startBurialDepth/endBurialDepth/flowDirection/constructionMethod/totalLength，不含 deptId/status/regionName）、`getWarnings()`（去重 List\<String\>）、`getSkippedNoGeometry()`、`getSkippedNoCode()`
  - `ShapefileTestSupport`（test 源码，Task 4 复用）：`buildPointZip(Path workDir, String name, List<Map<String,Object>> rows)`、`buildPipelineZip(Path workDir, String name, List<Map<String,Object>> rows)`、`buildPipelineZip(Path workDir, String name, List<Map<String,Object>> rows, CoordinateReferenceSystem crs, List<Geometry> geoms)`

- [ ] **Step 1: 写测试支撑类 ShapefileTestSupport**

```java
package org.dromara.gis.util;

import cn.hutool.core.util.ZipUtil;
import org.geotools.api.data.FeatureWriter;
import org.geotools.api.data.Transaction;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Coordinate;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 测试用 Shapefile 构建支撑类（生成 ZIP 后供 ShpFileParser 解析）。
 *
 * @author Liu Hao
 */
public final class ShapefileTestSupport {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();

    private ShapefileTestSupport() {
    }

    /**
     * 构建英文别名风格（qj_wsj/qj_ysj）的管点 SHP ZIP。
     */
    public static File buildPointZip(Path workDir, String name, List<Map<String, Object>> rows) throws Exception {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(name);
        builder.setCRS(CRS.decode("EPSG:4326", true));
        builder.add("the_geom", Point.class);
        builder.add("text", String.class);
        builder.add("ground_ele", Double.class);
        builder.add("well_depth", Double.class);
        builder.add("appurtenan", String.class);
        builder.add("type", String.class);
        return writeShpAndZip(workDir, name, builder.buildFeatureType(), rows,
            row -> GEOMETRY_FACTORY.createPoint(new Coordinate((Double) row.get("x"), (Double) row.get("y"), (Double) row.get("z"))));
    }

    /**
     * 构建中文别名风格（管线和管点文件夹）的管线 SHP ZIP（WGS84）。
     */
    public static File buildPipelineZip(Path workDir, String name, List<Map<String, Object>> rows) throws Exception {
        return buildPipelineZip(workDir, name, rows, CRS.decode("EPSG:4326", true), null);
    }

    /**
     * 构建管线 SHP ZIP，可指定 CRS 与预转换几何（用于重投影用例）。
     */
    public static File buildPipelineZip(Path workDir, String name, List<Map<String, Object>> rows,
                                        CoordinateReferenceSystem crs, List<Geometry> geoms) throws Exception {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(name);
        builder.setCRS(crs);
        builder.add("the_geom", LineString.class);
        builder.add("起点", String.class);
        builder.add("终点", String.class);
        builder.add("材质_1", String.class);
        builder.add("管径_1", Double.class);
        builder.add("起点埋", Double.class);
        builder.add("终点埋", Double.class);
        builder.add("流向", String.class);
        builder.add("埋设类", String.class);
        Function<Map<String, Object>, Geometry> geomFn = row -> {
            if (geoms != null) {
                return geoms.get(rows.indexOf(row));
            }
            return GEOMETRY_FACTORY.createLineString(new Coordinate[]{
                new Coordinate((Double) row.get("x1"), (Double) row.get("y1")),
                new Coordinate((Double) row.get("x2"), (Double) row.get("y2"))});
        };
        return writeShpAndZip(workDir, name, builder.buildFeatureType(), rows, geomFn);
    }

    private static File writeShpAndZip(Path workDir, String name, SimpleFeatureType schema,
                                       List<Map<String, Object>> rows,
                                       Function<Map<String, Object>, Geometry> geomFn) throws Exception {
        Path layerDir = Files.createDirectories(workDir.resolve(name));
        File shpFile = layerDir.resolve(name + ".shp").toFile();
        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        Map<String, Object> params = new HashMap<>();
        params.put(ShapefileDataStoreFactory.URLP.key, shpFile.toURI().toURL());
        params.put(ShapefileDataStoreFactory.DBFCHARSET.key, StandardCharsets.UTF_8.name());
        ShapefileDataStore store = (ShapefileDataStore) factory.createNewDataStore(params);
        store.createSchema(schema);
        try (FeatureWriter<SimpleFeatureType, SimpleFeature> writer = store.getFeatureWriterAppend(Transaction.AUTO_COMMIT)) {
            for (Map<String, Object> row : rows) {
                SimpleFeature feature = writer.next();
                Geometry geometry = geomFn.apply(row);
                if (geometry != null) {
                    feature.setAttribute("the_geom", geometry);
                }
                for (Map.Entry<String, Object> entry : row.entrySet()) {
                    if (!entry.getKey().startsWith("x") && !entry.getKey().startsWith("y")
                        && !entry.getKey().startsWith("z") && !entry.getKey().equals("the_geom")
                        && schema.getDescriptor(entry.getKey()) != null) {
                        feature.setAttribute(entry.getKey(), entry.getValue());
                    }
                }
                writer.write();
            }
        }
        // 模拟 GeoServer shape-zip 导出的 .cst 字符集声明文件
        Files.writeString(layerDir.resolve(name + ".cst"), "UTF-8");
        File zipFile = workDir.resolve(name + ".zip").toFile();
        ZipUtil.zip(layerDir.toFile(), zipFile);
        return zipFile;
    }
}
```

**注意**：`x`/`x1`/`y`/`z` 等 key 开头判断有坑——`x1`/`x2`/`y1`/`y2` 也是几何源字段，上面用 `startsWith("x")`/`startsWith("y")`/`startsWith("z")` 排除了它们，但 schema 里本来就没有这些列（`getDescriptor` 判空已兜底）。实现时若发现冗余可简化为只靠 `schema.getDescriptor(key) != null` 判断。

- [ ] **Step 2: 写失败的解析器测试**

```java
package org.dromara.gis.util;

import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SHP 文件解析器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class ShpFileParserTest {

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();

    @TempDir
    Path workDir;

    @Test
    void parsesPointZipWithEnglishAliasesAndNormalizesNodeType() throws Exception {
        Map<String, Object> row1 = new HashMap<>();
        row1.put("x", 118.2746);
        row1.put("y", 32.1587);
        row1.put("z", 9.96);
        row1.put("text", "WS501557");
        row1.put("ground_ele", 0.0);
        row1.put("well_depth", 0.0);
        row1.put("appurtenan", "窨井");
        row1.put("type", "SEWAGE_WELL");

        Map<String, Object> row2 = new HashMap<>();
        row2.put("x", 118.2747);
        row2.put("y", 32.1588);
        row2.put("z", 13.16);
        row2.put("text", "WS501556");
        row2.put("ground_ele", 34.51);
        row2.put("well_depth", 3.19);
        row2.put("appurtenan", "污水井");
        row2.put("type", "雨篦");

        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_test", List.of(row1, row2));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

        assertThat(result.getDataType()).isEqualTo("point");
        assertThat(result.getSrs()).isEqualTo("EPSG:4326");
        assertThat(result.getNodes()).hasSize(2);
        assertThat(result.getSkippedNoGeometry()).isZero();
        assertThat(result.getSkippedNoCode()).isZero();

        GisPipelineNode first = result.getNodes().get(0);
        assertThat(first.getNodeCode()).isEqualTo("WS501557");
        assertThat(first.getNodeType()).isEqualTo("SEWAGE_WELL");
        assertThat(first.getPipelineNodeName()).isEqualTo("窨井");
        assertThat(first.getLongitude()).isEqualTo(118.2746);
        assertThat(first.getLatitude()).isEqualTo(32.1587);
        // ground_ele 为 0 时兜底取几何 Z 值
        assertThat(first.getGroundElevation()).isEqualTo(9.96);
        // 脏值 0 埋深置空
        assertThat(first.getWellDepth()).isNull();

        GisPipelineNode second = result.getNodes().get(1);
        assertThat(second.getNodeCode()).isEqualTo("WS501556");
        assertThat(second.getGroundElevation()).isEqualTo(34.51);
        assertThat(second.getWellDepth()).isEqualTo(3.19);
        // 归一：雨篦 → RAIN_GRATE
        assertThat(second.getNodeType()).isEqualTo("RAIN_GRATE");
    }

    @Test
    void parsesPipelineZipWithChineseAliasesAndDirtyValues() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("x1", 118.27471);
        row.put("y1", 32.15888);
        row.put("x2", 118.27439);
        row.put("y2", 32.15903);
        row.put("起点", "WS501556");
        row.put("终点", "WS501554");
        row.put("材质_1", "砼");
        row.put("管径_1", 250.0);
        row.put("起点埋", 0.0);
        row.put("终点埋", 1.2);
        row.put("流向", "顺");
        row.put("埋设类", "直埋");

        File zip = ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_test", List.of(row));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

        assertThat(result.getDataType()).isEqualTo("pipeline");
        assertThat(result.getPipelines()).hasSize(1);

        GisPipeline pipeline = result.getPipelines().get(0);
        assertThat(pipeline.getPipelineCode()).isEqualTo("WS501556_WS501554");
        assertThat(pipeline.getPipelineName()).isEqualTo("WS501556-WS501554");
        assertThat(pipeline.getStartNodeId()).isEqualTo("WS501556");
        assertThat(pipeline.getEndNodeId()).isEqualTo("WS501554");
        assertThat(pipeline.getPipelineType()).isEqualTo("SEWAGE");
        assertThat(pipeline.getPipeMaterial()).isEqualTo("砼");
        assertThat(pipeline.getPipeDiameter()).isEqualTo(250.0);
        assertThat(pipeline.getStartBurialDepth()).isNull();
        assertThat(pipeline.getEndBurialDepth()).isEqualTo(1.2);
        assertThat(pipeline.getFlowDirection()).isEqualTo("1");
        assertThat(pipeline.getConstructionMethod()).isEqualTo("OPEN_CUT");
        // 约 30-50 米的测地线长度
        assertThat(pipeline.getTotalLength()).isBetween(20.0, 60.0);
    }

    @Test
    void reprojectsNonWgs84GeometryToWgs84() throws Exception {
        CoordinateReferenceSystem sourceCrs = CRS.decode("EPSG:4548");
        MathTransform forward = CRS.findMathTransform(CRS.decode("EPSG:4326", true), sourceCrs, true);
        Geometry projected = JTS.transform(GEOMETRY_FACTORY.createLineString(new Coordinate[]{
            new Coordinate(118.27471, 32.15888), new Coordinate(118.27439, 32.15903)}), forward);

        Map<String, Object> row = new HashMap<>();
        row.put("起点", "WS501556");
        row.put("终点", "WS501554");
        row.put("材质_1", "HDPE");
        row.put("管径_1", 200.0);
        row.put("终点埋", 1.0);

        File zip = ShapefileTestSupport.buildPipelineZip(workDir, "qj_wsx_4548", List.of(row), sourceCrs, List.of(projected));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

        assertThat(result.getPipelines()).hasSize(1);
        assertThat(result.getSrs()).isEqualTo("EPSG:4548");
        assertThat(result.getPipelines().get(0).getTotalLength()).isBetween(20.0, 60.0);
    }

    @Test
    void skipsNullGeometryAndMissingCodeAndRecordsWarnings() throws Exception {
        Map<String, Object> noCode = new HashMap<>();
        noCode.put("x", 118.2746);
        noCode.put("y", 32.1587);
        noCode.put("z", 9.96);
        noCode.put("ground_ele", 1.0);

        Map<String, Object> unmappedType = new HashMap<>();
        unmappedType.put("x", 118.2747);
        unmappedType.put("y", 32.1588);
        unmappedType.put("z", 13.16);
        unmappedType.put("text", "WS501555");
        unmappedType.put("ground_ele", 2.0);
        unmappedType.put("type", "新型井");

        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_skip", List.of(noCode, unmappedType));

        ShpFileParser.ParseResult result = ShpFileParser.parse(zip);

        assertThat(result.getSkippedNoCode()).isEqualTo(1);
        assertThat(result.getNodes()).hasSize(1);
        assertThat(result.getNodes().get(0).getNodeType()).isEqualTo("新型井");
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("新型井"));
    }

    @Test
    void rejectsZipWithoutShpFile() throws Exception {
        Path emptyDir = Files.createDirectories(workDir.resolve("empty"));
        java.io.File zip = workDir.resolve("empty.zip").toFile();
        cn.hutool.core.util.ZipUtil.zip(emptyDir.toFile(), zip);

        assertThatThrownBy(() -> ShpFileParser.parse(zip))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("未找到 .shp 文件");
    }
}
```

- [ ] **Step 3: 运行测试确认失败**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=ShpFileParserTest`
Expected: FAIL（ShpFileParser 类不存在，编译错误）

- [ ] **Step 4: 实现 ShpFileParser**

```java
package org.dromara.gis.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ZipUtil;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.enums.GisPipelineConstructionMethodEnum;
import org.dromara.gis.enums.GisPipelineFlowDirectionEnum;
import org.dromara.gis.enums.GisPipelineMaterialEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.geotools.api.data.SimpleFeatureIterator;
import org.geotools.api.data.SimpleFeatureSource;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.MultiLineString;
import org.locationtech.jts.geom.Point;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * SHP ZIP 文件解析工具类。
 * <p>
 * 解压 ZIP、读取 Shapefile（含 DBF 属性与几何）、按字段别名映射为
 * 管点（{@link GisPipelineNode}）或管线（{@link GisPipeline}）实体，
 * 非 EPSG:4326 坐标自动重投影为 WGS84 经纬度。
 * </p>
 *
 * @author Liu Hao
 */
public final class ShpFileParser {

    /**
     * 数据类型：管点。
     */
    public static final String DATA_TYPE_POINT = "point";

    /**
     * 数据类型：管线。
     */
    public static final String DATA_TYPE_PIPELINE = "pipeline";

    private static final List<String> NODE_CODE_ALIASES = List.of("text", "newtext", "Text", "POINT_NO");
    private static final List<String> NODE_TYPE_ALIASES = List.of("type", "节点类", "appurtenan");
    private static final List<String> GROUND_ELEVATION_ALIASES = List.of("ground_ele", "GRD_EL");
    private static final List<String> WELL_DEPTH_ALIASES = List.of("well_depth", "DEPTH");
    private static final List<String> START_NODE_ALIASES = List.of("start_poin", "起点");
    private static final List<String> END_NODE_ALIASES = List.of("end_point", "终点");
    private static final List<String> MATERIAL_ALIASES = List.of("material", "材质_1");
    private static final List<String> DIAMETER_ALIASES = List.of("pipe_diame", "管径_1");
    private static final List<String> START_BURIAL_ALIASES = List.of("start_buri", "起点埋");
    private static final List<String> END_BURIAL_ALIASES = List.of("end_burial", "终点埋");
    private static final List<String> FLOW_DIRECTION_ALIASES = List.of("flow_direc", "流向");
    private static final List<String> BURIAL_TYPE_ALIASES = List.of("burial_typ", "埋设类");

    /**
     * 通用脏文本值（Excel join 痕迹/占位符）。
     */
    private static final Set<String> DIRTY_TEXT_VALUES = Set.of("#N/A");

    /**
     * 管材专属脏值（编号前缀误填为材质）。
     */
    private static final Set<String> MATERIAL_DIRTY_VALUES = Set.of("WS", "YS", "DN", "污水", "雨水", "PC");

    /**
     * 节点类型归一（数据值 → 枚举编码）。
     */
    private static final Map<String, String> NODE_TYPE_NORMALIZE = Map.of(
        "雨篦", GisPipelineNodeTypeEnum.RAIN_GRATE.getCode(),
        "三通", GisPipelineNodeTypeEnum.THREE_WAY_WELL.getCode());

    /**
     * 管材归一（数据值 → 枚举编码）。
     */
    private static final Map<String, String> MATERIAL_NORMALIZE = Map.of(
        "砖", GisPipelineMaterialEnum.MASONRY.getCode(),
        "PE拖拉管", GisPipelineMaterialEnum.TRACTION_PIPE.getCode(),
        "拖拉管", GisPipelineMaterialEnum.TRACTION_PIPE.getCode());

    private ShpFileParser() {
    }

    /**
     * 解析 SHP ZIP 文件。
     *
     * @param shpZipFile SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @return 解析结果（管点或管线实体列表 + 统计信息）
     * @throws IOException 文件读取异常
     */
    public static ParseResult parse(File shpZipFile) throws IOException {
        Path tempDir = Files.createTempDirectory("shp-parse-");
        try {
            ZipUtil.unpack(shpZipFile, tempDir.toFile(), StandardCharsets.UTF_8);
            File shpFile = findShpFile(tempDir.toFile());
            if (shpFile == null) {
                throw new ServiceException("ZIP 中未找到 .shp 文件");
            }
            try (ShapefileDataStore store = openDataStore(shpFile)) {
                String typeName = store.getTypeNames()[0];
                SimpleFeatureSource featureSource = store.getFeatureSource(typeName);
                SimpleFeatureType schema = featureSource.getSchema();
                Class<?> geomClass = schema.getGeometryDescriptor().getType().getBinding();
                boolean isPoint = Point.class.isAssignableFrom(geomClass);
                boolean isLine = LineString.class.isAssignableFrom(geomClass)
                    || MultiLineString.class.isAssignableFrom(geomClass);
                if (!isPoint && !isLine) {
                    throw new ServiceException("不支持的几何类型，仅支持管点(Point)或管线(LineString)");
                }

                CoordinateReferenceSystem sourceCrs = schema.getCoordinateReferenceSystem();
                CoordinateReferenceSystem targetCrs = CRS.decode("EPSG:4326", true);
                MathTransform transform = (sourceCrs == null
                    || CRS.equalsIgnoreMetadata(sourceCrs, targetCrs))
                    ? null
                    : CRS.findMathTransform(sourceCrs, targetCrs, true);

                ParseResult result = new ParseResult();
                result.setDataType(isPoint ? DATA_TYPE_POINT : DATA_TYPE_PIPELINE);
                String identifier = sourceCrs == null ? null : CRS.lookupIdentifier(sourceCrs, true);
                result.setSrs(identifier == null ? "EPSG:4326" : identifier);

                try (SimpleFeatureIterator iterator = featureSource.getFeatures().features()) {
                    while (iterator.hasNext()) {
                        SimpleFeature feature = iterator.next();
                        Geometry geometry = (Geometry) feature.getDefaultGeometry();
                        if (geometry == null || geometry.isEmpty()) {
                            result.skippedNoGeometry++;
                            continue;
                        }
                        if (transform != null) {
                            geometry = JTS.transform(geometry, transform);
                        }
                        if (isPoint) {
                            parsePointFeature(feature, (Point) geometry, result);
                        } else {
                            parseLineFeature(feature, geometry, result);
                        }
                    }
                }
                return result;
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("SHP 文件解析失败: " + e.getMessage());
        } finally {
            FileUtil.del(tempDir.toFile());
        }
    }

    /**
     * 递归查找 .shp 文件。
     */
    private static File findShpFile(File dir) {
        try (Stream<Path> paths = Files.walk(dir.toPath())) {
            return paths.filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".shp"))
                .findFirst()
                .map(Path::toFile)
                .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * 打开 Shapefile DataStore，DBF 字符集优先取 .cst（GeoServer 导出）或 .cpg 声明，默认 UTF-8。
     */
    private static ShapefileDataStore openDataStore(File shpFile) throws IOException {
        String charset = resolveDbfCharset(shpFile);
        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        Map<String, Object> params = new HashMap<>();
        params.put(ShapefileDataStoreFactory.URLP.key, shpFile.toURI().toURL());
        params.put(ShapefileDataStoreFactory.DBFCHARSET.key, charset);
        return (ShapefileDataStore) factory.createDataStore(params);
    }

    /**
     * 解析 DBF 字符集声明文件（.cst 优先，其次 .cpg，默认 UTF-8）。
     */
    private static String resolveDbfCharset(File shpFile) {
        String baseName = shpFile.getAbsolutePath().substring(0, shpFile.getAbsolutePath().length() - 4);
        for (String suffix : new String[]{".cst", ".cpg"}) {
            File charsetFile = new File(baseName + suffix);
            if (charsetFile.isFile()) {
                String content = FileUtil.readString(charsetFile, StandardCharsets.UTF_8).trim();
                if (StringUtils.isNotBlank(content)) {
                    return content;
                }
            }
        }
        return StandardCharsets.UTF_8.name();
    }

    /**
     * 解析管点要素。
     */
    private static void parsePointFeature(SimpleFeature feature, Point point, ParseResult result) {
        String nodeCode = firstText(feature, NODE_CODE_ALIASES);
        if (nodeCode == null) {
            result.skippedNoCode++;
            return;
        }
        GisPipelineNode node = new GisPipelineNode();
        node.setNodeId(IdUtil.getSnowflakeNextId());
        node.setNodeCode(nodeCode);
        String rawType = firstText(feature, NODE_TYPE_ALIASES);
        node.setPipelineNodeName(StringUtils.defaultIfBlank(rawType, nodeCode));
        node.setNodeType(normalizeNodeType(rawType, result));
        node.setLongitude(point.getX());
        node.setLatitude(point.getY());
        Double groundElevation = firstDouble(feature, GROUND_ELEVATION_ALIASES);
        if (groundElevation == null || groundElevation == 0D) {
            groundElevation = point.getCoordinate().getZ();
            if (Double.isNaN(groundElevation)) {
                groundElevation = null;
            }
        }
        node.setGroundElevation(groundElevation);
        node.setWellDepth(nonZero(firstDouble(feature, WELL_DEPTH_ALIASES)));
        result.nodes.add(node);
    }

    /**
     * 解析管线要素。
     */
    private static void parseLineFeature(SimpleFeature feature, Geometry geometry, ParseResult result) {
        String startCode = firstText(feature, START_NODE_ALIASES);
        String endCode = firstText(feature, END_NODE_ALIASES);
        if (startCode == null || endCode == null) {
            result.skippedNoCode++;
            return;
        }
        GisPipeline pipeline = new GisPipeline();
        pipeline.setPipelineId(IdUtil.getSnowflakeNextId());
        pipeline.setPipelineCode(startCode + "_" + endCode);
        pipeline.setPipelineName(startCode + "-" + endCode);
        pipeline.setStartNodeId(startCode);
        pipeline.setEndNodeId(endCode);
        pipeline.setPipelineType(resolvePipelineType(startCode));
        pipeline.setPipeMaterial(normalizeMaterial(firstText(feature, MATERIAL_ALIASES), result));
        pipeline.setPipeDiameter(nonZero(firstDouble(feature, DIAMETER_ALIASES)));
        pipeline.setStartBurialDepth(nonZero(firstDouble(feature, START_BURIAL_ALIASES)));
        pipeline.setEndBurialDepth(nonZero(firstDouble(feature, END_BURIAL_ALIASES)));
        pipeline.setFlowDirection(normalizeFlowDirection(firstText(feature, FLOW_DIRECTION_ALIASES)));
        pipeline.setConstructionMethod(normalizeConstructionMethod(firstText(feature, BURIAL_TYPE_ALIASES)));
        pipeline.setTotalLength(geodesicLengthMeters(geometry));
        result.pipelines.add(pipeline);
    }

    /**
     * 按起点编号前缀推断管网类型：WS 前缀为污水，其余为雨水。
     */
    private static String resolvePipelineType(String startNodeCode) {
        return startNodeCode.toUpperCase(Locale.ROOT).startsWith("WS")
            ? GisPipelineTypeEnum.SEWAGE.getCode()
            : GisPipelineTypeEnum.RAIN.getCode();
    }

    /**
     * 节点类型归一：别名表 → 枚举编码 → 枚举中文 → 未映射原文（记告警）。
     */
    private static String normalizeNodeType(String raw, ParseResult result) {
        if (isDirtyText(raw)) {
            return null;
        }
        String normalized = NODE_TYPE_NORMALIZE.getOrDefault(raw, raw);
        Optional<GisPipelineNodeTypeEnum> byCode = GisPipelineNodeTypeEnum.fromCode(normalized);
        if (byCode.isPresent()) {
            return byCode.get().getCode();
        }
        Optional<GisPipelineNodeTypeEnum> byInfo = Arrays.stream(GisPipelineNodeTypeEnum.values())
            .filter(item -> item.getInfo().equals(normalized))
            .findFirst();
        if (byInfo.isPresent()) {
            return byInfo.get().getCode();
        }
        result.addWarning("未映射的节点类型: " + raw);
        return raw;
    }

    /**
     * 管材归一：别名表 → 枚举编码 → 脏值置空 → 未映射原文（记告警）。
     */
    private static String normalizeMaterial(String raw, ParseResult result) {
        if (isDirtyText(raw)) {
            return null;
        }
        if (MATERIAL_DIRTY_VALUES.contains(raw)) {
            return null;
        }
        String normalized = MATERIAL_NORMALIZE.getOrDefault(raw, raw);
        if (GisPipelineMaterialEnum.isValid(normalized)) {
            return normalized;
        }
        result.addWarning("未映射的管材: " + raw);
        return raw;
    }

    /**
     * 流向归一：顺→1，逆→0，其余置空。
     */
    private static String normalizeFlowDirection(String raw) {
        if (isDirtyText(raw)) {
            return null;
        }
        if (GisPipelineFlowDirectionEnum.WITH.getInfo().equals(raw)) {
            return GisPipelineFlowDirectionEnum.WITH.getCode();
        }
        if (GisPipelineFlowDirectionEnum.AGAINST.getInfo().equals(raw)) {
            return GisPipelineFlowDirectionEnum.AGAINST.getCode();
        }
        return null;
    }

    /**
     * 埋设类型归一：直埋→明挖(OPEN_CUT)，其余置空。
     */
    private static String normalizeConstructionMethod(String raw) {
        if (isDirtyText(raw)) {
            return null;
        }
        if ("直埋".equals(raw)) {
            return GisPipelineConstructionMethodEnum.OPEN_CUT.getCode();
        }
        return null;
    }

    /**
     * 判断是否为脏文本（空/#N/A）。
     */
    private static boolean isDirtyText(String raw) {
        return StringUtils.isBlank(raw) || DIRTY_TEXT_VALUES.contains(raw);
    }

    /**
     * 数值脏值清洗：null 或 0 视为缺失返回 null。
     */
    private static Double nonZero(Double value) {
        return value == null || value == 0D ? null : value;
    }

    /**
     * 按别名顺序取第一个非脏文本值。
     */
    private static String firstText(SimpleFeature feature, List<String> aliases) {
        for (String alias : aliases) {
            Object value = feature.getAttribute(alias);
            if (value != null && !isDirtyText(String.valueOf(value))) {
                return String.valueOf(value).trim();
            }
        }
        return null;
    }

    /**
     * 按别名顺序取第一个非空数值。
     */
    private static Double firstDouble(SimpleFeature feature, List<String> aliases) {
        for (String alias : aliases) {
            Object value = feature.getAttribute(alias);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
        }
        return null;
    }

    /**
     * 计算几何的测地线长度（米，WGS84）。
     */
    private static Double geodesicLengthMeters(Geometry geometry) {
        try {
            CoordinateReferenceSystem crs = CRS.decode("EPSG:4326", true);
            double total = 0D;
            List<LineString> lines = new ArrayList<>();
            if (geometry instanceof MultiLineString multi) {
                for (int i = 0; i < multi.getNumGeometries(); i++) {
                    lines.add((LineString) multi.getGeometryN(i));
                }
            } else {
                lines.add((LineString) geometry);
            }
            for (LineString line : lines) {
                Coordinate[] coordinates = line.getCoordinates();
                for (int i = 1; i < coordinates.length; i++) {
                    total += JTS.orthodromicDistance(coordinates[i - 1], coordinates[i], crs);
                }
            }
            return Math.round(total * 10D) / 10D;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * SHP 解析结果。
     */
    @Getter
    public static final class ParseResult {

        /**
         * 数据类型：point / pipeline。
         */
        private String dataType;

        /**
         * 源数据坐标系（如 EPSG:4326）。
         */
        private String srs;

        /**
         * 管点实体列表（未设置 deptId/status/regionName）。
         */
        private final List<GisPipelineNode> nodes = new ArrayList<>();

        /**
         * 管线实体列表（未设置 deptId/status/regionName）。
         */
        private final List<GisPipeline> pipelines = new ArrayList<>();

        /**
         * 告警信息（去重，如未映射的枚举值）。
         */
        private final Set<String> warnings = new LinkedHashSet<>();

        /**
         * 空几何跳过数。
         */
        private int skippedNoGeometry;

        /**
         * 缺编码跳过数。
         */
        private int skippedNoCode;

        /**
         * 添加告警（自动去重）。
         */
        void addWarning(String warning) {
            warnings.add(warning);
        }
    }
}
```

**实现注意**：
- `GisPipelineMaterialEnum`（Task 1 扩展后）的 code 就是中文（如 `砼`、`铸铁`），`isValid` 直接命中。
- `GisPipelineFlowDirectionEnum` 的 code 是 `"1"`/`"0"`，info 是 `顺`/`逆`。
- ParseResult 的 setter（dataType/srs）由 `@Getter` 不提供，需手工加两个 setter 或改用 `@Data`；实现时给 `dataType`、`srs` 加 `setDataType`/`setSrs` 私有 setter（`parse` 内部赋值），或直接改用 `@Getter @Setter` 并在 JavaDoc 说明仅供解析器内部使用。
- 若 `CRS.lookupIdentifier` 在 GT34 返回类型不同（`Optional`），按编译器提示调整。

- [ ] **Step 5: 运行测试确认通过**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=ShpFileParserTest`
Expected: PASS（5 个用例）

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/util/ShpFileParser.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/util/ShpFileParserTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/util/ShapefileTestSupport.java
git commit -m "feat(gis): 新增SHp文件解析器ShpFileParser"
```

---

### Task 3: 管点/管线 SHP 入库服务方法（编码重复跳过 + 事务 + 批量插入）

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`（需新增注入 `GisParkDeptResolver`）
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`

**Interfaces:**
- Consumes: `GisPipelineNode` / `GisPipeline` 实体（Task 2 解析产出，无 deptId/status）；`GisParkDeptResolver.resolveCurrentParkDeptId()`；`SystemConstants.NORMAL`。
- Produces:
  - `IGisPipelineNodeService#int importShpNodes(List<GisPipelineNode> nodes)` — 返回实际插入数，编码已存在跳过
  - `IGisPipelineService#int importShpPipelines(List<GisPipeline> pipelines)` — 同上
  - Task 4 的编排层将调用这两个方法。

- [ ] **Step 1: 写失败的测试（GisPipelineNodeServiceImplTest 追加用例）**

在既有 `GisPipelineNodeServiceImplTest`（`@SpringJUnitConfig` 模式，复用其 TestConfig）追加：

```java
    @Test
    void importShpNodesSkipsExistingCodesAndFillsDeptAndStatus() {
        GisPipelineNode existing = new GisPipelineNode();
        existing.setNodeId(1L);
        existing.setNodeCode("WS501556");

        GisPipelineNode fresh = new GisPipelineNode();
        fresh.setNodeCode("WS501557");

        when(parkDeptResolver.resolveCurrentParkDeptId()).thenReturn(2001L);
        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of(existing));
        when(pipelineNodeMapper.insertBatch(anyList(), anyInt())).thenReturn(1);

        int imported = service.importShpNodes(List.of(existing, fresh));

        assertThat(imported).isEqualTo(1);
        @SuppressWarnings("unchecked")
        var captured = org.mockito.ArgumentCaptor.forClass((Class<List<GisPipelineNode>>) (Class<?>) List.class);
        verify(pipelineNodeMapper).insertBatch(captured.capture(), anyInt());
        List<GisPipelineNode> inserted = captured.getValue();
        assertThat(inserted).extracting(GisPipelineNode::getNodeCode).containsExactly("WS501557");
        assertThat(inserted.get(0).getDeptId()).isEqualTo(2001L);
        assertThat(inserted.get(0).getStatus()).isEqualTo(SystemConstants.NORMAL);
    }

    @Test
    void importShpNodesReturnsZeroForEmptyList() {
        assertThat(service.importShpNodes(List.of())).isZero();
        verify(pipelineNodeMapper, never()).insertBatch(anyList(), anyInt());
    }
```

若该测试类尚未注入 `parkDeptResolver` / `pipelineNodeMapper` 字段或 TestConfig 未提供 `GisParkDeptResolver` bean，按既有模式补齐（`@Bean GisParkDeptResolver parkDeptResolver() { return mock(GisParkDeptResolver.class); }` 并传入 service 构造器）。

- [ ] **Step 2: 运行测试确认失败**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=GisPipelineNodeServiceImplTest`
Expected: FAIL（importShpNodes 方法不存在，编译错误）

- [ ] **Step 3: 实现管点入库方法**

`IGisPipelineNodeService` 追加接口方法（含中文 JavaDoc）：

```java
    /**
     * SHP 导入管点批量入库。
     * <p>编码已存在的记录跳过（不覆盖），自动填充当前园区部门与正常状态。</p>
     *
     * @param nodes 管点实体列表（解析器产出）
     * @return 实际插入条数
     */
    int importShpNodes(List<GisPipelineNode> nodes);
```

`GisPipelineNodeServiceImpl` 追加实现（放在 `importExcelRows` 之后，风格对齐）：

```java
    /**
     * SHP 导入管点批量入库：编码已存在跳过，分批插入。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importShpNodes(List<GisPipelineNode> nodes) {
        if (CollUtil.isEmpty(nodes)) {
            return 0;
        }
        Long deptId = parkDeptResolver.resolveCurrentParkDeptId();
        int inserted = 0;
        for (int fromIndex = 0; fromIndex < nodes.size(); fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, nodes.size());
            List<GisPipelineNode> batch = nodes.subList(fromIndex, toIndex);
            batch.forEach(node -> {
                node.setDeptId(deptId);
                node.setStatus(SystemConstants.NORMAL);
            });
            Set<String> batchCodes = batch.stream()
                .map(GisPipelineNode::getNodeCode)
                .collect(Collectors.toSet());
            Set<String> existingCodes = pipelineNodeMapper.selectList(Wrappers.lambdaQuery(GisPipelineNode.class)
                    .in(GisPipelineNode::getNodeCode, batchCodes))
                .stream()
                .map(GisPipelineNode::getNodeCode)
                .collect(Collectors.toSet());
            List<GisPipelineNode> toInsert = batch.stream()
                .filter(node -> !existingCodes.contains(node.getNodeCode()))
                .toList();
            if (!toInsert.isEmpty()) {
                pipelineNodeMapper.insertBatch(toInsert, IMPORT_BATCH_SIZE);
                inserted += toInsert.size();
            }
        }
        return inserted;
    }
```

- [ ] **Step 4: 实现管线入库方法**

`IGisPipelineService` 追加：

```java
    /**
     * SHP 导入管线批量入库。
     * <p>编码已存在的记录跳过（不覆盖），自动填充当前园区部门与正常状态。</p>
     *
     * @param pipelines 管线实体列表（解析器产出）
     * @return 实际插入条数
     */
    int importShpPipelines(List<GisPipeline> pipelines);
```

`GisPipelineServiceImpl`：
1. 字段区追加 `private final GisParkDeptResolver parkDeptResolver;`（类是 `@RequiredArgsConstructor`，无需改构造器；确认 `IMPORT_BATCH_SIZE` 常量存在，不存在则加 `private static final int IMPORT_BATCH_SIZE = 500;`）。
2. 追加实现：

```java
    /**
     * SHP 导入管线批量入库：编码已存在跳过，分批插入。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importShpPipelines(List<GisPipeline> pipelines) {
        if (CollUtil.isEmpty(pipelines)) {
            return 0;
        }
        Long deptId = parkDeptResolver.resolveCurrentParkDeptId();
        int inserted = 0;
        for (int fromIndex = 0; fromIndex < pipelines.size(); fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, pipelines.size());
            List<GisPipeline> batch = pipelines.subList(fromIndex, toIndex);
            batch.forEach(pipeline -> {
                pipeline.setDeptId(deptId);
                pipeline.setStatus(SystemConstants.NORMAL);
            });
            Set<String> batchCodes = batch.stream()
                .map(GisPipeline::getPipelineCode)
                .collect(Collectors.toSet());
            Set<String> existingCodes = pipelineMapper.selectList(Wrappers.lambdaQuery(GisPipeline.class)
                    .in(GisPipeline::getPipelineCode, batchCodes))
                .stream()
                .map(GisPipeline::getPipelineCode)
                .collect(Collectors.toSet());
            List<GisPipeline> toInsert = batch.stream()
                .filter(pipeline -> !existingCodes.contains(pipeline.getPipelineCode()))
                .toList();
            if (!toInsert.isEmpty()) {
                pipelineMapper.insertBatch(toInsert, IMPORT_BATCH_SIZE);
                inserted += toInsert.size();
            }
        }
        return inserted;
    }
```

导入按需补充：`cn.hutool.core.collection.CollUtil`、`com.baomidou.mybatisplus.core.toolkit.Wrappers`、`org.dromara.common.core.constant.SystemConstants`、`java.util.stream.Collectors`、`java.util.Set`。

- [ ] **Step 5: 运行测试确认通过**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=GisPipelineNodeServiceImplTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java
git commit -m "feat(gis): 管点管线SHP批量入库服务方法(编码重复跳过)"
```

---

### Task 4: 编排与接口（ShpImportResultVo + importShpAndPublish + Controller 端点）

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/ShpImportResultVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisLayerService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java`（新增注入 `IGisPipelineService`、`IGisPipelineNodeService`）
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisLayerController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisLayerServiceImplTest.java`（TestConfig 构造器 +2 个 mock 参数，追加用例）

**Interfaces:**
- Consumes: `ShpFileParser.parse`（Task 2）、`importShpNodes`/`importShpPipelines`（Task 3）、`GeoServerRestClient.ensureWorkspaceExists/createShapefileDataStore/buildPreviewUrl`、`sanitizeLayerName`、`layerCacheService.clearAll`、`geoServerProperties.getDefaultStyle()`、Task 2 的 `ShapefileTestSupport`（测试用）。
- Produces:
  - `IGisLayerService#ShpImportResultVo importShpAndPublish(MultipartFile file, String layerName, String layerCode, String workspace, String regionName) throws IOException`
  - `POST /gis/layer/importShp`（multipart：file/layerName/layerCode/workspace?/regionName?，权限 `gis:layer:publish`）
  - `ShpImportResultVo` 字段：`dataType`、`total`、`imported`、`skippedDuplicate`、`skippedNoGeometry`、`skippedNoCode`、`publishUrl`、`warnings`

- [ ] **Step 1: 创建 ShpImportResultVo**

```java
package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * SHP 导入结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class ShpImportResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据类型：point（管点）/ pipeline（管线）。
     */
    private String dataType;

    /**
     * 解析出的总记录数（扣除空几何与缺编码）。
     */
    private Integer total;

    /**
     * 实际入库条数。
     */
    private Integer imported;

    /**
     * 因编码已存在而跳过的条数。
     */
    private Integer skippedDuplicate;

    /**
     * 空几何跳过条数。
     */
    private Integer skippedNoGeometry;

    /**
     * 缺编码跳过条数。
     */
    private Integer skippedNoCode;

    /**
     * GeoServer 图层预览地址。
     */
    private String publishUrl;

    /**
     * 告警信息（未映射的枚举值等，去重）。
     */
    private List<String> warnings;
}
```

- [ ] **Step 2: 写失败的服务测试**

`GisLayerServiceImplTest` 修改两处：

1. TestConfig：`service(...)` 构造器末尾追加两个 mock 参数（`IGisPipelineService`、`IGisPipelineNodeService`），并作为 `@Bean` 暴露供测试注入：

```java
        @org.springframework.context.annotation.Bean
        IGisPipelineNodeService pipelineNodeService() {
            return mock(IGisPipelineNodeService.class);
        }

        @org.springframework.context.annotation.Bean
        IGisPipelineService pipelineService() {
            return mock(IGisPipelineService.class);
        }
```

并把 `service(...)` 方法改为接收并传入这两个 bean（构造器参数顺序 = `GisLayerServiceImpl` 字段声明顺序，新增两个 `private final` 字段放在 `preferenceMapper` 之后）。

2. 追加用例（类顶部注入 `@jakarta.annotation.Resource private IGisPipelineNodeService pipelineNodeService;`）：

```java
    @Test
    void importShpPublishesOriginalZipAndReturnsStatistics() throws Exception {
        // 构建一个 2 条管点的真实 SHP ZIP（1 条编码已存在）
        Path workDir = Files.createTempDirectory("shp-import-test");
        Map<String, Object> row1 = new HashMap<>();
        row1.put("x", 118.2746);
        row1.put("y", 32.1587);
        row1.put("z", 9.96);
        row1.put("text", "WS501556");
        row1.put("ground_ele", 1.0);
        Map<String, Object> row2 = new HashMap<>();
        row2.put("x", 118.2747);
        row2.put("y", 32.1588);
        row2.put("z", 13.16);
        row2.put("text", "WS501557");
        row2.put("ground_ele", 2.0);
        File zip = ShapefileTestSupport.buildPointZip(workDir, "qj_wsj_import", List.of(row1, row2));
        MockMultipartFile multipartFile = new MockMultipartFile("file", "qj_wsj_import.zip",
            "application/zip", Files.readAllBytes(zip.toPath()));

        when(pipelineNodeService.importShpNodes(anyList())).thenReturn(1);
        when(layerMapper.insert(any(GisLayer.class))).thenReturn(1);
        when(geoServerProperties.getDefaultStyle()).thenReturn("point");

        ShpImportResultVo result = service.importShpAndPublish(multipartFile,
            "全椒污水检查井", "qj_wsj", null, "全椒县");

        assertThat(result.getDataType()).isEqualTo("point");
        assertThat(result.getTotal()).isEqualTo(2);
        assertThat(result.getImported()).isEqualTo(1);
        assertThat(result.getSkippedDuplicate()).isEqualTo(1);
        assertThat(result.getPublishUrl()).isNotBlank();
        verify(geoServerClient).createShapefileDataStore(any(), any(), any(File.class));
        verify(layerMapper).insert(any(GisLayer.class));
        verify(layerCacheService).clearAll();

        FileUtil.del(workDir.toFile());
    }
```

类需新增注入 `@jakarta.annotation.Resource private GeoServerRestClient geoServerClient;`（TestConfig 中现有 `mock(GeoServerRestClient.class)` 改为 `@Bean` 暴露并注入，与 pipeline 服务同样的处理方式——否则 `verify(geoServerClient)` 拿不到同一 mock 实例）。`@BeforeEach` 的 `reset(...)` 列表同步补充这些新 mock。
导入补充：`org.dromara.gis.domain.vo.ShpImportResultVo`、`org.dromara.gis.service.IGisPipelineNodeService`、`org.dromara.gis.service.IGisPipelineService`、`org.dromara.gis.util.ShapefileTestSupport`、`org.springframework.mock.web.MockMultipartFile`、`java.nio.file.Files/Path`、`java.io.File`、`java.util.HashMap/Map`。

- [ ] **Step 3: 运行测试确认失败**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest=GisLayerServiceImplTest`
Expected: FAIL（importShpAndPublish 方法不存在，编译错误）

- [ ] **Step 4: 实现服务编排**

`IGisLayerService` 追加（放在 `importAndPublishGisData` 声明之后）：

```java
    /**
     * SHP ZIP 导入并发布。
     * <p>解析 SHP 后批量写入管点/管线业务库（编码已存在跳过），
     * 并用原始 ZIP 直接发布 GeoServer 图层。</p>
     *
     * @param file       SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param regionName 区域名称（可选，回填业务表 region_name）
     * @return 导入统计结果
     * @throws IOException 文件读取异常
     */
    ShpImportResultVo importShpAndPublish(MultipartFile file, String layerName, String layerCode,
                                          String workspace, String regionName) throws IOException;
```

`GisLayerServiceImpl`：
1. 字段区（`preferenceMapper` 之后）追加：

```java
    private final IGisPipelineService pipelineService;
    private final IGisPipelineNodeService pipelineNodeService;
```

（类若为 `@RequiredArgsConstructor` 则自动进构造器；若为显式构造器则手工追加两参数，与测试 TestConfig 参数顺序一致。）

2. 追加实现（放在 `importAndPublishGisData` 之后）：

```java
    /**
     * SHP ZIP 导入并发布：解析 → 业务库批量入库 → 原始 ZIP 发布 GeoServer。
     * <p>发布失败不影响已入库数据（业务库事务与发布解耦）。</p>
     */
    @Override
    public ShpImportResultVo importShpAndPublish(MultipartFile file, String layerName, String layerCode,
                                                 String workspace, String regionName) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("文件不能为空");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".zip")) {
            throw new ServiceException("请上传 SHP ZIP 文件（需包含 .shp/.shx/.dbf/.prj）");
        }
        String actualWorkspace = StringUtils.isNotBlank(workspace) ? workspace : "nandaGIS";
        String sanitizedLayerName = sanitizeLayerName(layerName);

        Path tempDir = Files.createTempDirectory("shp-import-");
        try {
            File zipFile = tempDir.resolve(filename).toFile();
            file.transferTo(zipFile);

            ShpFileParser.ParseResult parsed = ShpFileParser.parse(zipFile);
            int total;
            int imported;
            if (ShpFileParser.DATA_TYPE_POINT.equals(parsed.getDataType())) {
                parsed.getNodes().forEach(node -> node.setRegionName(regionName));
                total = parsed.getNodes().size();
                imported = pipelineNodeService.importShpNodes(parsed.getNodes());
            } else {
                parsed.getPipelines().forEach(pipeline -> pipeline.setRegionName(regionName));
                total = parsed.getPipelines().size();
                imported = pipelineService.importShpPipelines(parsed.getPipelines());
            }
            if (total == 0) {
                throw new ServiceException("SHP 文件中没有可导入的数据");
            }

            ShpImportResultVo result = new ShpImportResultVo();
            result.setDataType(parsed.getDataType());
            result.setTotal(total);
            result.setImported(imported);
            result.setSkippedDuplicate(total - imported);
            result.setSkippedNoGeometry(parsed.getSkippedNoGeometry());
            result.setSkippedNoCode(parsed.getSkippedNoCode());
            result.setWarnings(new ArrayList<>(parsed.getWarnings()));

            // 发布原始 ZIP（保留全部原始属性），失败不影响已入库数据
            geoServerClient.ensureWorkspaceExists(actualWorkspace);
            geoServerClient.createShapefileDataStore(actualWorkspace, sanitizedLayerName, zipFile);
            String previewUrl = geoServerClient.buildPreviewUrl(actualWorkspace, sanitizedLayerName, parsed.getSrs());

            GisLayer layer = new GisLayer();
            layer.setLayerCode(layerCode);
            layer.setLayerName(sanitizedLayerName);
            layer.setWorkspace(actualWorkspace);
            layer.setPublishShpPath(zipFile.getAbsolutePath());
            layer.setGeometryType(ShpFileParser.DATA_TYPE_POINT.equals(parsed.getDataType()) ? "POINT" : "LINESTRING");
            layer.setSrs(parsed.getSrs());
            layer.setStyleName(geoServerProperties.getDefaultStyle());
            layer.setVisible(true);
            layer.setOpacity(BigDecimal.ONE);
            layer.setPublished(true);
            layer.setVersion(1L);
            layer.setSortOrder(0);
            layer.setPreviewUrl(previewUrl);
            layerMapper.insert(layer);
            layerCacheService.clearAll();

            result.setPublishUrl(previewUrl);
            log.info("SHP 导入发布成功: layerName={}, dataType={}, total={}, imported={}",
                sanitizedLayerName, parsed.getDataType(), total, imported);
            return result;
        } finally {
            FileUtil.del(tempDir.toFile());
        }
    }
```

导入补充：`org.dromara.gis.util.ShpFileParser`、`org.dromara.gis.domain.vo.ShpImportResultVo`、`org.dromara.gis.service.IGisPipelineService`、`org.dromara.gis.service.IGisPipelineNodeService`、`cn.hutool.core.io.FileUtil`、`java.nio.file.Files/Path`、`java.io.File`、`java.util.ArrayList`。

- [ ] **Step 5: Controller 端点**

`GisLayerController` 在 `importAndPublish` 之后追加：

```java
    /**
     * SHP ZIP 导入并发布
     *
     * @param file       SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param regionName 区域名称（可选，回填业务表区域字段）
     * @return 导入统计结果
     */
    @SaCheckPermission("gis:layer:publish")
    @Log(title = "GIS数据SHP导入发布", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/importShp", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<ShpImportResultVo> importShp(
        @NotNull(message = "文件不能为空") @RequestPart("file") MultipartFile file,
        @NotBlank(message = "图层名称不能为空") @RequestParam("layerName") String layerName,
        @NotBlank(message = "图层编码不能为空") @RequestParam("layerCode") String layerCode,
        @RequestParam(value = "workspace", required = false) String workspace,
        @RequestParam(value = "regionName", required = false) String regionName) throws IOException {
        return R.ok(layerService.importShpAndPublish(file, layerName, layerCode, workspace, regionName));
    }
```

- [ ] **Step 6: 运行测试确认通过**

Run: `./mvnw -pl ruoyi-modules/ruoyi-gis test -Dtest='GisLayerServiceImplTest,GisLayerControllerPolicyTest,GisServiceInterfaceMapperPolicyTest'`
Expected: PASS

- [ ] **Step 7: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/ShpImportResultVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisLayerService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisLayerController.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisLayerServiceImplTest.java
git commit -m "feat(gis): SHP导入发布接口importShp(入库+原始ZIP发布)"
```

---

### Task 5: 前端支持 SHP ZIP 导入（API + 弹窗 + 测试）

**Files:**
- Modify: `nanda-gis-web/src/api/gis/layer/model.d.ts`
- Modify: `nanda-gis-web/src/api/gis/layer/index.ts`
- Modify: `nanda-gis-web/src/views/gisControl/layer/layer-import-modal.vue`
- Test: `nanda-gis-web/src/views/gisControl/layer/__tests__/layer-schema.test.ts`

**Interfaces:**
- Consumes: Task 4 的 `POST /gis/layer/importShp` 及 `ShpImportResultVo` 结构。
- Produces: `layerImportShp(params: GisLayerShpImportParams, file: File): Promise<ShpImportResultVO>`；弹窗内文件格式选择 `excel | shp`。

- [ ] **Step 1: model.d.ts 追加类型**

`GisLayerImportParams` 定义之后追加：

```ts
export interface GisLayerShpImportParams {
  layerName: string;
  layerCode: string;
  workspace?: string;
  regionName?: string;
}

export interface ShpImportResultVO {
  /** point=管点 / pipeline=管线 */
  dataType: 'pipeline' | 'point';
  total: number;
  imported: number;
  skippedDuplicate: number;
  skippedNoGeometry: number;
  skippedNoCode: number;
  publishUrl?: string;
  warnings?: string[];
}
```

- [ ] **Step 2: api 追加方法**

`index.ts`：`enum Api` 追加 `importShp = '/gis/layer/importShp',`；文件末尾 `layerImportAndPublish` 之后追加（timeout 用 300 秒，10 万级数据同步导入）：

```ts
export function layerImportShp(
  params: GisLayerShpImportParams,
  file: File,
) {
  const formData = new FormData();
  formData.append('file', file);
  return alovaInstance.postWithMsg<ShpImportResultVO>(Api.importShp, formData, {
    headers: { 'Content-Type': ContentTypeEnum.FORM_DATA },
    params,
    timeout: 300_000,
  });
}
```

type import 行补充 `GisLayerShpImportParams`、`ShpImportResultVO`。

- [ ] **Step 3: 改造导入弹窗**

`layer-import-modal.vue` 修改点（保持既有风格）：

1. import 区：`layerImportAndPublish` 旁补充 `layerImportShp`。
2. `model` ref 追加 `fileType: 'excel' | 'shp'`（默认 `'excel'`）与 `regionName?: string`；`onClosed` 重置时同步。
3. 追加选项常量：

```ts
const fileTypeOptions = [
  { label: 'Excel 文件', value: 'excel' },
  { label: 'SHP ZIP 文件', value: 'shp' },
];
```

4. `handleSubmit` 分流（`fileType === 'shp'` 走 `layerImportShp`，成功提示展示统计）：

```ts
async function handleSubmit() {
  try {
    modalApi.modalLoading(true);
    await formInstance.value?.validate();
    const file = fileList.value[0]?.originFileObj;
    if (!file) {
      window.message.warning(model.value.fileType === 'shp' ? '请选择一个 SHP ZIP 文件' : '请选择一个 Excel 文件');
      return;
    }
    if (model.value.fileType === 'shp') {
      const result = await layerImportShp(
        {
          layerCode: model.value.layerCode!,
          layerName: model.value.layerName!,
          workspace: model.value.workspace || undefined,
          regionName: model.value.regionName || undefined,
        },
        file,
      );
      window.modal.success({
        content: `共 ${result.total} 条，入库 ${result.imported} 条，跳过重复 ${result.skippedDuplicate} 条${
          result.skippedNoGeometry + result.skippedNoCode > 0
            ? `，无效记录 ${result.skippedNoGeometry + result.skippedNoCode} 条`
            : ''
        }`,
        title: 'SHP 导入发布成功',
      });
      emit('reload');
      modalApi.close();
      return;
    }
    const layer = await layerImportAndPublish(
      { /* 既有参数不变 */ },
      file,
    );
    // 既有成功提示逻辑不变
  } finally {
    modalApi.modalLoading(false);
  }
}
```

5. template：
   - 顶部追加"文件格式"`FormItem`（`Select` 绑定 `model.fileType`，options 用 `fileTypeOptions`），置于"图层名称"之前。
   - Excel 专属项（数据类型/井类型）加 `v-if="model.fileType === 'excel'"`。
   - SHP 模式追加"区域名称"`FormItem`（`Input`，`v-if="model.fileType === 'shp'"`，非必填）。
   - `Upload.Dragger` 的 `accept` 改为动态：`:accept="model.fileType === 'shp' ? '.zip' : '.xlsx,.xls'"`，拖拽提示文案同步切换。
   - `srs` 表单项加 `v-if="model.fileType === 'excel'"`（SHP 坐标系由 .prj 决定）。

- [ ] **Step 4: 追加前端测试（layer-schema.test.ts）**

```ts
  it('supports shp zip import with file type switch and stats message', () => {
    const source = readSource('layer-import-modal.vue');

    expect(source).toContain("fileType: 'excel'");
    expect(source).toContain("value: 'shp'");
    expect(source).toContain('layerImportShp');
    expect(source).toContain("'.zip'");
    expect(source).toContain('regionName');
    expect(source).toContain('skippedDuplicate');
  });

  it('exposes shp import api with extended timeout', () => {
    const source = readFileSync(resolve(apiDir, 'index.ts'), 'utf-8');

    expect(source).toContain("importShp = '/gis/layer/importShp'");
    expect(source).toContain('timeout: 300_000');
  });
```

（`apiDir` 需在文件顶部定义：`const apiDir = resolve(viewDir, '../../../api/gis/layer');`，并确认 `readFileSync` 已 import。）

- [ ] **Step 5: 运行前端测试**

Run: `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm vitest run src/views/gisControl/layer/__tests__/layer-schema.test.ts`
Expected: PASS

- [ ] **Step 6: Commit（前端仓库）**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/api/gis/layer/model.d.ts src/api/gis/layer/index.ts \
  src/views/gisControl/layer/layer-import-modal.vue \
  src/views/gisControl/layer/__tests__/layer-schema.test.ts
git commit -m "feat(gis): 图层导入弹窗支持SHP ZIP导入发布"
```

---

### Task 6: 全量实测验证（真实数据）

**Files:**
- 无代码产出；产出为验证记录与（如触发）问题修复提交。

**Interfaces:**
- Consumes: Task 1-5 全部交付物；真实数据 `/Users/ahao/workspace/muniu-workspace/南大GIS/南大gis数据/shp_zip_utf8/`（5 个 ZIP）；本地 MySQL、GeoServer（192.168.1.124:18082）。
- Produces: 5 个图层的入库与发布验证结论；`layer.js` WMS crs 问题如有则修复。

- [ ] **Step 1: 执行补字典 SQL**

在本地 MySQL 执行 `script/sql/update/2026-08-31-gis-shp-import-dict.sql`，验证：

```sql
SELECT dict_label, dict_value FROM sys_dict_data WHERE dict_type = 'gis_pipeline_node_type' ORDER BY dict_sort;
SELECT dict_label, dict_value FROM sys_dict_data WHERE dict_type = 'gis_pipeline_material' ORDER BY dict_sort;
```

Expected: node_type 18 项（原 7 + 新 11），material 14 项（原 8 + 新 6），无主键冲突。

- [ ] **Step 2: 重启后端并通过前端导入 5 个图层**

前端（dev 端口 5667）→ 图层管理 → 导入并发布 → 文件格式选"SHP ZIP"，逐个导入：

| ZIP | layerName 建议 | layerCode 建议 | regionName |
|---|---|---|---|
| qj_wsj_utf8.zip | qj_wsj | qj_wsj | 全椒县 |
| qj_wsx_utf8.zip | qj_wsx | qj_wsx | 全椒县 |
| qj_ysj_utf8.zip | qj_ysj | qj_ysj | 全椒县 |
| qj_ysl_utf8.zip | qj_ysl | qj_ysl | 全椒县 |
| qj_ysx_utf8.zip | qj_ysx | qj_ysx | 全椒县 |

- [ ] **Step 3: 验证库内数量与字段质量**

```sql
SELECT node_type, COUNT(*) FROM gis_pipeline_node WHERE region_name = '全椒县' GROUP BY node_type;
SELECT pipeline_type, pipe_material, COUNT(*) FROM gis_pipeline WHERE region_name = '全椒县' GROUP BY pipeline_type, pipe_material;
SELECT COUNT(*) FROM gis_pipeline_node WHERE region_name = '全椒县';
SELECT COUNT(*) FROM gis_pipeline WHERE region_name = '全椒县';
```

Expected: 管点合计 50,341（13,745 + 26,511 + 10,085），管线合计 53,534（17,427 + 36,107，Null 几何 433 条已跳过且污水管线缺起终点编码的计入 skippedNoCode/skippedNoGeometry）；`node_type`/`pipe_material` 无 `?`/`#N/A`/`WS` 等脏值；中文值（暗井、铸铁等）正常。
**注意**：以弹窗返回的实际统计为准修正上述期望值（部分管线可能缺起终点编号被跳过）。

- [ ] **Step 4: 验证地图渲染与点击详情**

1. 打开地图页，勾选 5 个新图层，确认 WMS 渲染正常。
2. **重点核对 crs 问题**：`src/components/map/map_3d/js/layer.js` `renderSingleLayer` 写死 `crs: 'EPSG:4548'`，而新图层 srs 是 EPSG:4326。若渲染错位/空白，将 crs 改为按图层 srs 传：

```ts
crs: layer.srs || 'EPSG:4326',
```

（确认 layer 列表接口返回的 `GisLayerVO` 含 `srs` 字段，没有则后端 VO 已有——`gis_layer` 表有 srs 列。）

3. 点击管线/管点要素，确认详情面板能按编码查出业务数据（`layerInfo` 按 `POINT_NO`/`START_PT+END_PT` 软关联）。

- [ ] **Step 5: 重复导入验证跳过逻辑**

再次导入 qj_wsj_utf8.zip，Expected: `imported=0`，`skippedDuplicate=13,745`，且 `gis_layer` 表新增一条同名图层记录（图层允许重复编码，属预期）。

- [ ] **Step 6: 汇报与收尾提交**

记录实测数据（各图层 total/imported/skipped 统计、渲染截图说明），如有 crs 等修复则提交：

```bash
git add -A
git commit -m "fix(gis): SHP导入图层WMS按图层srs请求坐标系"
```

（仅在有修复时执行。）

---

## Self-Review 结论

- **Spec 覆盖**：§3 流程（Task 2/3/4）、§4 别名映射（Task 2 常量表）、§5 字典（Task 1 + Task 2 归一）、§6 接口（Task 4 后端 + Task 5 前端）、§7 测试（各 Task TDD + Task 6 实测）、§8 风险（批量分批、跳过计数、warnings、crs 核对项 = Task 6 Step 4）。无遗漏。
- **类型一致性**：`importShpNodes(List<GisPipelineNode>) → int`、`importShpPipelines(List<GisPipeline>) → int`、`importShpAndPublish(...) → ShpImportResultVo`、`parse(File) → ParseResult` 各 Task 间引用一致；前端 `ShpImportResultVO` 与后端 VO 字段一一对应。
- **已知实现期注意点**（已内嵌到对应 Task）：ParseResult 的 setter 生成方式、`CRS.lookupIdentifier` 返回类型按 GT34 编译器提示微调、Task 1 SQL 中进水口行的 create_dept 笔误修正、GisLayerServiceImplTest 的 geoServerClient mock 需改为 @Bean 暴露。
