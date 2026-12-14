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
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import java.io.File;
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
     *
     * @param workDir 临时工作目录
     * @param name    图层名（同时作为目录名与文件名）
     * @param rows    属性数据行（x/y/z 为几何源字段，其余为属性）
     * @return 生成的 SHP ZIP 文件
     * @throws Exception 构建异常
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
     *
     * @param workDir 临时工作目录
     * @param name    图层名（同时作为目录名与文件名）
     * @param rows    属性数据行（x1/y1/x2/y2 为几何源字段，其余为属性）
     * @return 生成的 SHP ZIP 文件
     * @throws Exception 构建异常
     */
    public static File buildPipelineZip(Path workDir, String name, List<Map<String, Object>> rows) throws Exception {
        return buildPipelineZip(workDir, name, rows, CRS.decode("EPSG:4326", true), null);
    }

    /**
     * 构建管线 SHP ZIP，可指定 CRS 与预转换几何（用于重投影用例）。
     *
     * @param workDir 临时工作目录
     * @param name    图层名（同时作为目录名与文件名）
     * @param rows    属性数据行
     * @param crs     坐标系（写入 .prj）
     * @param geoms   预转换几何列表（与 rows 一一对应，null 则按 x1/y1/x2/y2 生成）
     * @return 生成的 SHP ZIP 文件
     * @throws Exception 构建异常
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

    /**
     * 构建河道面状（Polygon）SHP ZIP：行字段 name/remark/x/y，几何为 (x,y) 附近约 0.001° 的方形面。
     */
    public static File buildRiverZip(Path workDir, String name, List<Map<String, Object>> rows) throws Exception {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(name);
        builder.setCRS(CRS.decode("EPSG:4326", true));
        builder.add("the_geom", Polygon.class);
        builder.add("名称_nam", String.class);
        builder.add("备注_des", String.class);
        // 行 key name/remark 映射到 DBF 字段名（DBF 字段名限长导致源数据列为 名称_nam/备注_des）；
        // x/y 保留在行内作为几何源字段（writeShpAndZip 会跳过 x/y/z 开头的 key 不写属性）
        List<Map<String, Object>> dbfRows = rows.stream().map(row -> {
            Map<String, Object> mapped = new HashMap<>();
            mapped.put("名称_nam", row.get("name"));
            mapped.put("备注_des", row.get("remark"));
            mapped.put("x", row.get("x"));
            mapped.put("y", row.get("y"));
            return mapped;
        }).toList();
        Function<Map<String, Object>, Geometry> geomFn = row -> {
            double x = (Double) row.get("x");
            double y = (Double) row.get("y");
            double d = 0.001;
            return GEOMETRY_FACTORY.createPolygon(new Coordinate[]{
                new Coordinate(x - d, y - d), new Coordinate(x + d, y - d),
                new Coordinate(x + d, y + d), new Coordinate(x - d, y + d),
                new Coordinate(x - d, y - d)});
        };
        return writeShpAndZip(workDir, name, builder.buildFeatureType(), dbfRows, geomFn);
    }

    /**
     * 构建河道线状（LineString）SHP ZIP：行字段 name/remark/x1/y1/x2/y2，几何为两点直线。
     *
     * @param workDir 临时工作目录
     * @param name    图层名（同时作为目录名与文件名）
     * @param rows    属性数据行（x1/y1/x2/y2 为几何源字段）
     * @return 生成的 SHP ZIP 文件
     * @throws Exception 构建异常
     */
    public static File buildRiverLineZip(Path workDir, String name, List<Map<String, Object>> rows) throws Exception {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(name);
        builder.setCRS(CRS.decode("EPSG:4326", true));
        builder.add("the_geom", LineString.class);
        builder.add("名称_nam", String.class);
        builder.add("备注_des", String.class);
        List<Map<String, Object>> dbfRows = rows.stream().map(row -> {
            Map<String, Object> mapped = new HashMap<>();
            mapped.put("名称_nam", row.get("name"));
            mapped.put("备注_des", row.get("remark"));
            mapped.put("x1", row.get("x1"));
            mapped.put("y1", row.get("y1"));
            mapped.put("x2", row.get("x2"));
            mapped.put("y2", row.get("y2"));
            return mapped;
        }).toList();
        Function<Map<String, Object>, Geometry> geomFn = row -> GEOMETRY_FACTORY.createLineString(new Coordinate[]{
            new Coordinate((Double) row.get("x1"), (Double) row.get("y1")),
            new Coordinate((Double) row.get("x2"), (Double) row.get("y2"))});
        return writeShpAndZip(workDir, name, builder.buildFeatureType(), dbfRows, geomFn);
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
        ZipUtil.zip(zipFile, true, layerDir.toFile());
        return zipFile;
    }
}
