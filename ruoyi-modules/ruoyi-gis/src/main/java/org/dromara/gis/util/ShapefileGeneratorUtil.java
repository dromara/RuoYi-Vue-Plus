package org.dromara.gis.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.domain.bo.GisPipelineExcelBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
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
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shapefile 文件生成工具类。
 * <p>
 * 使用 GeoTools 将管线数据（PipelineExcelBo）转换为 Shapefile 文件，
 * 包含 .shp、.shx、.dbf、.prj 文件。
 * </p>
 *
 * @author Liu Hao
 */
@Slf4j
public class ShapefileGeneratorUtil {

    /**
     * Shapefile 字段名最大长度（DBF 格式限制）。
     */
    private static final int MAX_FIELD_NAME_LENGTH = 10;

    /**
     * 几何工厂。
     */
    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory();

    /**
     * 生成管线 Shapefile 文件。
     *
     * @param pipelines  管线数据列表
     * @param outputPath 输出目录路径
     * @param fileName   文件名（不含扩展名）
     * @param srs        坐标系（如 EPSG:4548）
     * @return 生成的 .shp 文件路径
     * @throws IOException 文件操作异常
     */
    public static File generatePipelineShapefile(List<GisPipelineExcelBo> pipelines, String outputPath, String fileName, String srs) throws IOException {
        // 创建输出目录
        File outputDir = new File(outputPath);
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        // 构建文件路径
        File shpFile = new File(outputDir, fileName + ".shp");

        // 创建坐标系
        CoordinateReferenceSystem crs = createCoordinateReferenceSystem(srs);

        // 构建 FeatureType（Schema）
        SimpleFeatureType featureType = buildFeatureType(fileName, crs);

        // 创建 Shapefile DataStore
        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        Map<String, Object> params = new HashMap<>();
        params.put(ShapefileDataStoreFactory.URLP.key, shpFile.toURI().toURL());
        params.put(ShapefileDataStoreFactory.CREATE_SPATIAL_INDEX.key, Boolean.TRUE);
        params.put(ShapefileDataStoreFactory.DBFCHARSET.key, StandardCharsets.UTF_8.name());
        params.put(ShapefileDataStoreFactory.ENABLE_SPATIAL_INDEX.key, Boolean.TRUE);

        ShapefileDataStore dataStore = (ShapefileDataStore) factory.createNewDataStore(params);
        dataStore.createSchema(featureType);
        dataStore.forceSchemaCRS(crs);

        // 写入数据（Shapefile 为 FileDataStore，仅一个 type，getFeatureWriterAppend 无需 typeName）
        // GeoTools 30.0+ 写入模式：next() 创建空 feature → setAttribute() 赋值 → write() 无参提交
        FeatureWriter<SimpleFeatureType, SimpleFeature> writer = dataStore.getFeatureWriterAppend(Transaction.AUTO_COMMIT);

        try {
            for (GisPipelineExcelBo pipeline : pipelines) {
                // 创建几何对象（线）
                LineString line = createLineString(pipeline);
                if (line == null) {
                    log.warn("管线坐标无效，跳过: startPoint={}, endPoint={}", pipeline.getStartPointNo(), pipeline.getEndPointNo());
                    continue;
                }

                // next() 创建一个新的空 Feature 并返回引用
                SimpleFeature feature = writer.next();

                // 设置几何和属性（属性名须与 buildFeatureType 中定义一致）
                feature.setAttribute("the_geom", line);             // 几何字段
                feature.setAttribute("START_PT", pipeline.getStartPointNo());    // 起点点号
                feature.setAttribute("END_PT", pipeline.getEndPointNo());        // 终点点号
                feature.setAttribute("START_DP", pipeline.getStartBurialDepth());// 起点埋深
                feature.setAttribute("END_DP", pipeline.getEndBurialDepth());    // 终点埋深
                feature.setAttribute("BURIAL_TP", pipeline.getBurialType());     // 埋设类型
                feature.setAttribute("MATERIAL", pipeline.getMaterial());        // 材质
                feature.setAttribute("DIA", pipeline.getPipeDiameter());         // 管径
                feature.setAttribute("ROAD", pipeline.getRoad());                // 所在道路
                feature.setAttribute("PIPE_TP", pipeline.getPipeType());         // 所含管类
                feature.setAttribute("FLOW_DIR", pipeline.getFlowDirection());   // 流向
                feature.setAttribute("LENGTH", pipeline.getLength());            // 长度
                feature.setAttribute("START_EL", pipeline.getStartElevation());  // 赴点高程
                feature.setAttribute("END_EL", pipeline.getEndElevation());      // 终点高程
                feature.setAttribute("X1", pipeline.getX1());                    // 起点X
                feature.setAttribute("Y1", pipeline.getY1());                    // 赴点Y
                feature.setAttribute("H1", pipeline.getH1());                    // 赴点H
                feature.setAttribute("X2", pipeline.getX2());                    // 终点X
                feature.setAttribute("Y2", pipeline.getY2());                    // 终点Y
                feature.setAttribute("H2", pipeline.getH2());                    // 终点H
                feature.setAttribute("type", pipeline.getType());

                // 无参 write() 将当前 feature 写入
                writer.write();
            }
        } finally {
            writer.close();
            dataStore.dispose();
        }

        // 创建 .cpg 文件，指定 DBF 编码（解决中文乱码问题）
        File cpgFile = new File(outputDir, fileName + ".cpg");
        FileUtil.writeUtf8String("UTF-8", cpgFile);
        log.info("创建 .cpg 编码文件: {}", cpgFile.getAbsolutePath());

        log.info("Shapefile 生成完成: {}, 共 {} 条管线", shpFile.getAbsolutePath(), pipelines.size());
        return shpFile;
    }

    /**
     * 生成管点 Shapefile 文件。
     *
     * @param points     管点数据列表
     * @param outputPath 输出目录路径
     * @param fileName   文件名（不含扩展名）
     * @param srs        坐标系（如 EPSG:4548）
     * @return 生成的 .shp 文件路径
     * @throws IOException 文件操作异常
     */
    public static File generatePointShapefile(List<PipelineNodeExcelBo> points, String outputPath, String fileName, String srs) throws IOException {
        // 创建输出目录
        File outputDir = new File(outputPath);
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        // 构建文件路径
        File shpFile = new File(outputDir, fileName + ".shp");

        // 创建坐标系
        CoordinateReferenceSystem crs = createCoordinateReferenceSystem(srs);

        // 构建 FeatureType（Schema）- 点类型
        SimpleFeatureType featureType = buildPointFeatureType(fileName, crs);

        // 创建 Shapefile DataStore
        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        Map<String, Object> params = new HashMap<>();
        params.put(ShapefileDataStoreFactory.URLP.key, shpFile.toURI().toURL());
        params.put(ShapefileDataStoreFactory.CREATE_SPATIAL_INDEX.key, Boolean.TRUE);
        params.put(ShapefileDataStoreFactory.DBFCHARSET.key, StandardCharsets.UTF_8.name());
        params.put(ShapefileDataStoreFactory.ENABLE_SPATIAL_INDEX.key, Boolean.TRUE);

        ShapefileDataStore dataStore = (ShapefileDataStore) factory.createNewDataStore(params);
        dataStore.createSchema(featureType);
        dataStore.forceSchemaCRS(crs);

        // 写入数据
        FeatureWriter<SimpleFeatureType, SimpleFeature> writer = dataStore.getFeatureWriterAppend(Transaction.AUTO_COMMIT);

        try {
            for (PipelineNodeExcelBo point : points) {
                // 创建几何对象（点）
                Point geom = createPoint(point);
                if (geom == null) {
                    log.warn("管点坐标无效，跳过: pointNo={}", point.getPointNo());
                    continue;
                }

                SimpleFeature feature = writer.next();

                // 设置几何和属性
                feature.setAttribute("the_geom", geom);           // 几何字段
                feature.setAttribute("POINT_NO", point.getPointNo());     // 物探点号
                feature.setAttribute("ATTACH", point.getAnnex());    // 附属物
                feature.setAttribute("X", point.getX());                  // X坐标（数值）
                feature.setAttribute("Y", point.getY());                  // Y坐标（数值）
                feature.setAttribute("GRD_EL", point.getGroundElevation());// 地面高程
                feature.setAttribute("ROAD", point.getRoad());            // 所在道路
                feature.setAttribute("COVER_MT", point.getCoverMaterial()); // 井盖材质
                feature.setAttribute("COVER_SH", point.getCoverShape());   // 井盖形状
                feature.setAttribute("COVER_SZ", point.getCoverSize());    // 井盖尺寸
                feature.setAttribute("DEPTH", point.getWellDepth());           // 井深
                feature.setAttribute("PIPE_TP", point.getPipeType());      // 所含管类
                feature.setAttribute("type", point.getType());

                writer.write();
            }
        } finally {
            writer.close();
            dataStore.dispose();
        }

        // 创建 .cpg 文件，指定 DBF 编码（解决中文乱码问题）
        File cpgFile = new File(outputDir, fileName + ".cpg");
        FileUtil.writeUtf8String("UTF-8", cpgFile);
        log.info("创建 .cpg 编码文件: {}", cpgFile.getAbsolutePath());

        log.info("管点 Shapefile 生成完成: {}, 共 {} 个点", shpFile.getAbsolutePath(), points.size());
        return shpFile;
    }

    /**
     * 打包 Shapefile 相关文件为 ZIP。
     * <p>
     * GeoServer 上传 Shapefile 需要打包为 ZIP，包含 .shp/.shx/.dbf/.prj 文件。
     * </p>
     *
     * @param shpFile .shp 文件
     * @return ZIP 文件
     */
    public static File packageShapefileZip(File shpFile) {
        String baseName = shpFile.getName().replace(".shp", "");
        File parentDir = shpFile.getParentFile();

        // Shapefile 相关文件列表（包含 .cpg 编码文件）
        File[] relatedFiles = {
            shpFile,
            new File(parentDir, baseName + ".shx"),
            new File(parentDir, baseName + ".dbf"),
            new File(parentDir, baseName + ".prj"),
            new File(parentDir, baseName + ".cpg"), // 编码文件（解决中文乱码）
            new File(parentDir, baseName + ".fix"), // 可选
            new File(parentDir, baseName + ".qix")  // 可选，空间索引
        };

        // 过滤存在的文件
        List<File> existingFiles = new java.util.ArrayList<>();
        for (File f : relatedFiles) {
            if (f.exists()) {
                existingFiles.add(f);
            }
        }

        // 创建 ZIP 文件
        // ZipUtil.zip(zipFile, withSrcDir, srcFiles...) —— withSrcDir=false 表示只打包文件本身，不包含父目录路径
        File zipFile = new File(parentDir, baseName + ".zip");
        cn.hutool.core.util.ZipUtil.zip(zipFile, false, existingFiles.toArray(new File[0]));

        log.info("Shapefile ZIP 打包完成: {}, 包含 {} 个文件", zipFile.getAbsolutePath(), existingFiles.size());

        // 调试：打印 .prj 文件内容（坐标系定义）
        File prjFile = new File(parentDir, baseName + ".prj");
        if (prjFile.exists()) {
            try {
                String prjContent = FileUtil.readUtf8String(prjFile);
                log.info(".prj 文件内容: {}", prjContent);
            } catch (Exception e) {
                log.warn("读取 .prj 文件失败: {}", e.getMessage());
            }
        } else {
            log.warn(".prj 文件不存在！GeoServer 上传可能会失败");
        }

        return zipFile;
    }

    /**
     * 创建临时输出目录。
     *
     * @return 临时目录路径
     */
    public static String createTempOutputPath() {
        String tempDir = System.getProperty("java.io.tmpdir");
        String uniquePath = tempDir + "/gis/shp/" + IdUtil.fastSimpleUUID();
        FileUtil.mkdir(uniquePath);
        return uniquePath;
    }

    /**
     * 清理临时文件目录。
     *
     * @param tempPath 临时目录路径
     */
    public static void cleanupTempFiles(String tempPath) {
        try {
            FileUtil.del(new File(tempPath));
            log.debug("临时文件清理完成: {}", tempPath);
        } catch (Exception e) {
            log.warn("临时文件清理失败: {}", tempPath, e);
        }
    }

    /**
     * 创建坐标系引用。
     *
     * @param srs 坐标系字符串（如 EPSG:4548）
     * @return CoordinateReferenceSystem
     */
    private static CoordinateReferenceSystem createCoordinateReferenceSystem(String srs) {
        try {
            // GeoTools 需要不带 EPSG: 前缀的编码，如 "4548"
            String epsgCode = srs.toUpperCase().replace("EPSG:", "");
            CoordinateReferenceSystem crs = CRS.decode("EPSG:" + epsgCode);
            log.debug("坐标系创建成功: {}", srs);
            return crs;
        } catch (Exception e) {
            log.warn("坐标系解析失败: {}, 使用默认 CRS", srs);
            try {
                // 默认使用 EPSG:4548
                return CRS.decode("EPSG:4548");
            } catch (Exception ex) {
                log.error("默认坐标系创建失败", ex);
                throw new RuntimeException("无法创建坐标系: " + srs, ex);
            }
        }
    }

    /**
     * 构建 FeatureType（Schema）。
     * <p>
     * 定义 Shapefile 的几何类型和属性字段。
     * </p>
     *
     * @param typeName 类型名称
     * @param crs      坐标系
     * @return SimpleFeatureType
     */
    private static SimpleFeatureType buildFeatureType(String typeName, CoordinateReferenceSystem crs) {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(typeName);
        builder.setCRS(crs);

        // 几何字段（必须第一个）
        builder.add("the_geom", LineString.class);

        // 属性字段（注意 DBF 字段名限制 10 字符）
        // String 字段通过 length(int).add(name, type) 链式调用指定长度
        builder.length(50).add("START_PT", String.class);   // 起点点号
        builder.length(50).add("END_PT", String.class);     // 终点点号
        builder.add("START_DP", Double.class);              // 起点埋深
        builder.add("END_DP", Double.class);                // 终点埋深
        builder.length(20).add("BURIAL_TP", String.class);  // 埋设类型
        builder.length(20).add("MATERIAL", String.class);   // 材质
        builder.add("DIA", Double.class);                   // 管径
        builder.length(100).add("ROAD", String.class);      // 所在道路
        builder.length(20).add("PIPE_TP", String.class);    // 所含管类
        builder.length(10).add("FLOW_DIR", String.class);   // 流向
        builder.add("LENGTH", Double.class);                // 长度
        builder.add("START_EL", Double.class);              // 赴点高程
        builder.add("END_EL", Double.class);                // 终点高程
        builder.add("X1", Double.class);                    // 起点X
        builder.add("Y1", Double.class);                    // 赴点Y
        builder.add("H1", Double.class);                    // 赴点H
        builder.add("X2", Double.class);                    // 终点X
        builder.add("Y2", Double.class);                    // 终点Y
        builder.add("H2", Double.class);                    // 终点H
        builder.add("type",String.class);

        return builder.buildFeatureType();
    }

    /**
     * 创建线几何对象。
     *
     * @param pipeline 管线数据
     * @return LineString，如果坐标无效返回 null
     */
    private static LineString createLineString(GisPipelineExcelBo pipeline) {
        Double x1 = pipeline.getX1();
        Double y1 = pipeline.getY1();
        Double x2 = pipeline.getX2();
        Double y2 = pipeline.getY2();

        // 坐标校验
        if (x1 == null || y1 == null || x2 == null || y2 == null) {
            return null;
        }

        // 创建坐标点（使用 H 作为 Z 值，如果存在）
        Double h1 = pipeline.getH1();
        Double h2 = pipeline.getH2();

        Coordinate start = h1 != null ? new Coordinate(x1, y1, h1) : new Coordinate(x1, y1);
        Coordinate end = h2 != null ? new Coordinate(x2, y2, h2) : new Coordinate(x2, y2);

        return GEOMETRY_FACTORY.createLineString(new Coordinate[]{start, end});
    }

    /**
     * 构建管点 FeatureType（Schema）。
     *
     * @param typeName 类型名称
     * @param crs      坐标系
     * @return SimpleFeatureType
     */
    private static SimpleFeatureType buildPointFeatureType(String typeName, CoordinateReferenceSystem crs) {
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(typeName);
        builder.setCRS(crs);

        // 几何字段（必须第一个）- 点类型
        builder.add("the_geom", Point.class);

        // 属性字段（注意 DBF 字段名限制 10 字符）
        builder.length(50).add("POINT_NO", String.class);    // 物探点号
        builder.length(50).add("ATTACH", String.class);      // 附属物
        builder.add("X", Double.class);                      // X坐标
        builder.add("Y", Double.class);                      // Y坐标
        builder.add("GRD_EL", Double.class);                 // 地面高程
        builder.length(100).add("ROAD", String.class);       // 所在道路
        builder.length(20).add("COVER_MT", String.class);    // 井盖材质
        builder.length(20).add("COVER_SH", String.class);    // 井盖形状
        builder.length(50).add("COVER_SZ", String.class);    // 井盖尺寸
        builder.add("DEPTH", Double.class);                  // 井深
        builder.length(20).add("PIPE_TP", String.class);     // 所含管类
        builder.add("type",String.class);

        return builder.buildFeatureType();
    }

    /**
     * 创建点几何对象。
     *
     * @param point 管点数据
     * @return Point，如果坐标无效返回 null
     */
    private static Point createPoint(PipelineNodeExcelBo point) {
        Double x = point.getX();
        Double y = point.getY();

        // 坐标校验
        if (x == null || y == null) {
            return null;
        }

        return GEOMETRY_FACTORY.createPoint(new Coordinate(x, y));
    }
}
