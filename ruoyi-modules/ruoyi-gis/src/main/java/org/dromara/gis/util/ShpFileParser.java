package org.dromara.gis.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ZipUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.enums.GisLayerGeometryTypeEnum;
import org.dromara.gis.enums.GisPipelineConstructionMethodEnum;
import org.dromara.gis.enums.GisPipelineFlowDirectionEnum;
import org.dromara.gis.enums.GisPipelineMaterialEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.geotools.api.data.SimpleFeatureSource;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.api.referencing.operation.MathTransform;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.data.simple.SimpleFeatureIterator;
import org.geotools.geojson.geom.GeometryJSON;
import org.geotools.geometry.jts.JTS;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.MultiLineString;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * SHP ZIP 文件解析工具类。
 * <p>
 * 解压 ZIP、读取 Shapefile（含 DBF 属性与几何）、按字段别名映射为
 * 管点（{@link GisPipelineNode}）、管线（{@link GisPipeline}）或
 * 河道（{@link GisRiver}，每图斑一条）实体，
 * 非 EPSG:4326 坐标自动重投影为 WGS84 经纬度。
 * </p>
 *
 * @author Liu Hao
 */
@Slf4j
public final class ShpFileParser {

    /**
     * 数据类型：管点。
     */
    public static final String DATA_TYPE_POINT = "point";

    /**
     * 数据类型：管线。
     */
    public static final String DATA_TYPE_PIPELINE = "pipeline";

    /**
     * 数据类型：河道。
     */
    public static final String DATA_TYPE_RIVER = "river";

    /**
     * 数据类型：排水户。
     */
    public static final String DATA_TYPE_ENTERPRISE = "enterprise";

    /**
     * 河道名称字段别名。
     */
    private static final List<String> RIVER_NAME_ALIASES = List.of("名称_nam", "名称", "name", "O_Name");

    /**
     * 河道备注字段别名。
     */
    private static final List<String> RIVER_REMARK_ALIASES = List.of("备注_des", "备注", "O_Com");

    /**
     * 排水户名称字段别名（name 优先，name_index 兜底，含大小写变体）。
     */
    private static final List<String> ENTERPRISE_NAME_ALIASES = List.of("name", "NAME", "名称", "name_index", "NAME_INDEX");

    /**
     * 排水户地址字段别名。
     */
    private static final List<String> ENTERPRISE_ADDR_ALIASES = List.of("addr", "ADDR", "地址", "address");

    /**
     * 排水户标准标签字段别名。
     */
    private static final List<String> ENTERPRISE_STD_TAG_ALIASES = List.of("std_tag", "STD_TAG", "标签");

    /**
     * 排水户相关河道字段别名（DBF 字段名超10字符被截断为 Related_ri，含大小写变体）。
     */
    private static final List<String> ENTERPRISE_RELATED_RIVER_ALIASES =
        List.of("Related_ri", "RELATED_RI", "related_river", "相关河道");

    /**
     * 排水户相关检测点字段别名（DBF 字段名超10字符被截断为 related_st，含大小写变体）。
     */
    private static final List<String> ENTERPRISE_RELATED_STATION_ALIASES =
        List.of("related_st", "RELATED_ST", "related_station", "相关检测点");

    /**
     * 无名称图斑的自动命名前缀。
     */
    private static final String UNNAMED_RIVER_PREFIX = "未命名水系-";

    /**
     * 测地面积计算用的地球半径（米）。
     */
    private static final double EARTH_RADIUS_METERS = 6371008.8D;

    /**
     * 解析进度日志输出间隔（条）。
     */
    private static final long PARSE_PROGRESS_INTERVAL = 10_000L;

    /**
     * 管点编码字段别名。
     */
    private static final List<String> NODE_CODE_ALIASES = List.of("text", "newtext", "Text", "POINT_NO");

    /**
     * 管点类型字段别名（编码值，如 SEWAGE_WELL）。
     */
    private static final List<String> NODE_TYPE_ALIASES = List.of("type", "节点类", "appurtenan");

    /**
     * 管点名称字段别名（中文描述值，如 窨井）。
     */
    private static final List<String> NODE_NAME_ALIASES = List.of("appurtenan", "节点类");

    /**
     * 地面高程字段别名。
     */
    private static final List<String> GROUND_ELEVATION_ALIASES = List.of("ground_ele", "GRD_EL");

    /**
     * 井深字段别名。
     */
    private static final List<String> WELL_DEPTH_ALIASES = List.of("well_depth", "DEPTH");

    /**
     * 起点编号字段别名。
     */
    private static final List<String> START_NODE_ALIASES = List.of("start_poin", "起点");

    /**
     * 终点编号字段别名。
     */
    private static final List<String> END_NODE_ALIASES = List.of("end_point", "终点");

    /**
     * 管材字段别名。
     */
    private static final List<String> MATERIAL_ALIASES = List.of("material", "材质_1");

    /**
     * 管径字段别名。
     */
    private static final List<String> DIAMETER_ALIASES = List.of("pipe_diame", "管径_1");

    /**
     * 起点埋深字段别名。
     */
    private static final List<String> START_BURIAL_ALIASES = List.of("start_buri", "起点埋");

    /**
     * 终点埋深字段别名。
     */
    private static final List<String> END_BURIAL_ALIASES = List.of("end_burial", "终点埋");

    /**
     * 流向字段别名。
     */
    private static final List<String> FLOW_DIRECTION_ALIASES = List.of("flow_direc", "流向");

    /**
     * 埋设类型字段别名。
     */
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
     * 解析 SHP ZIP 文件（按显式数据类型解析，并校验与文件几何类型一致）。
     *
     * @param shpZipFile SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @param dataType   数据类型：point/pipeline/river
     * @return 解析结果（管点、管线或河道实体列表 + 统计信息）
     * @throws IOException 文件读取异常
     */
    /**
     * 将 SHP ZIP 重打包为 GeoServer 发布所需的平铺结构。
     * <p>
     * GeoServer 的 {@code file.shp?configure=all} 上传存在两个约束：
     * .shp 位于子目录时只建 DataStore 不发布图层（返回 202 静默失败）；
     * 发布出的图层名取 ZIP 内 .shp 文件名而非 DataStore 名。
     * 因此发布前必须将 .shp 及同名附属文件平铺并统一改名为图层名，
     * 同时保证 .cst 字符集声明存在（UTF-8，DBF 中文属性依赖）。
     *
     * @param sourceZip 原始 ZIP
     * @param layerName 目标图层名（重打包后 .shp 基名）
     * @param targetDir 输出目录
     * @return 重打包后的 ZIP 文件（layerName.zip）
     */
    public static File repackShapefileZip(File sourceZip, String layerName, Path targetDir) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(sourceZip)) {
            // 取第一个 .shp 条目所在目录与基名（多组 shp 时仅取第一组）
            String shpEntryName = zip.stream()
                .filter(entry -> !entry.isDirectory())
                .map(java.util.zip.ZipEntry::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".shp"))
                .findFirst()
                .orElseThrow(() -> new ServiceException("ZIP 中未找到 .shp 文件"));
            String shpDir = shpEntryName.contains("/")
                ? shpEntryName.substring(0, shpEntryName.lastIndexOf('/') + 1)
                : "";
            String shpBase = shpEntryName.substring(shpDir.length(),
                shpEntryName.length() - ".shp".length());

            File outZip = targetDir.resolve(layerName + ".zip").toFile();
            boolean hasCst = false;
            try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                    Files.newOutputStream(outZip.toPath()), StandardCharsets.UTF_8)) {
                for (java.util.zip.ZipEntry entry : zip.stream().filter(e -> !e.isDirectory()).toList()) {
                    String name = entry.getName();
                    String parent = name.contains("/")
                        ? name.substring(0, name.lastIndexOf('/') + 1)
                        : "";
                    String fileName = name.substring(name.lastIndexOf('/') + 1);
                    // 仅复制与目标 .shp 同目录、同基名的附属文件，平铺改名为图层名
                    if (!parent.equals(shpDir) || !fileName.startsWith(shpBase + ".")) {
                        continue;
                    }
                    String extension = fileName.substring(shpBase.length());
                    zos.putNextEntry(new java.util.zip.ZipEntry(layerName + extension));
                    zip.getInputStream(entry).transferTo(zos);
                    zos.closeEntry();
                    if (extension.equalsIgnoreCase(".cst")) {
                        hasCst = true;
                    }
                }
                if (!hasCst) {
                    // 补写字符集声明（GeoServer shape-zip 约定，内容为编码名）
                    zos.putNextEntry(new java.util.zip.ZipEntry(layerName + ".cst"));
                    zos.write("UTF-8".getBytes(StandardCharsets.UTF_8));
                    zos.closeEntry();
                }
            }
            return outZip;
        } catch (IOException e) {
            throw new ServiceException("SHP ZIP 重打包失败：" + e.getMessage(), e);
        }
    }

    public static ParseResult parse(File shpZipFile, String dataType) throws IOException {

        Path tempDir = Files.createTempDirectory("shp-parse-");
        try {
            ZipUtil.unzip(shpZipFile, tempDir.toFile(), StandardCharsets.UTF_8);
            File shpFile = findShpFile(tempDir.toFile());
            if (shpFile == null) {
                throw new ServiceException("ZIP 中未找到 .shp 文件");
            }
            ShapefileDataStore store = openDataStore(shpFile);
            try {
                String typeName = store.getTypeNames()[0];
                SimpleFeatureSource featureSource = store.getFeatureSource(typeName);
                SimpleFeatureType schema = featureSource.getSchema();
                Class<?> geomClass = schema.getGeometryDescriptor().getType().getBinding();
                boolean isPoint = Point.class.isAssignableFrom(geomClass);
                boolean isLine = LineString.class.isAssignableFrom(geomClass)
                    || MultiLineString.class.isAssignableFrom(geomClass);
                boolean isPolygon = Polygon.class.isAssignableFrom(geomClass)
                    || MultiPolygon.class.isAssignableFrom(geomClass);
                String normalizedDataType = normalizeDataType(dataType);
                validateDataTypeMatchesGeometry(normalizedDataType, isPoint, isLine, isPolygon);

                CoordinateReferenceSystem sourceCrs = schema.getCoordinateReferenceSystem();
                CoordinateReferenceSystem targetCrs = CRS.decode("EPSG:4326", true);
                MathTransform transform = (sourceCrs == null
                    || CRS.equalsIgnoreMetadata(sourceCrs, targetCrs))
                    ? null
                    : CRS.findMathTransform(sourceCrs, targetCrs, true);

                ParseResult result = new ParseResult();
                result.setDataType(normalizedDataType);
                result.setGeometryType(isPoint ? GisLayerGeometryTypeEnum.POINT.getCode()
                    : (isLine ? GisLayerGeometryTypeEnum.LINESTRING.getCode()
                    : GisLayerGeometryTypeEnum.POLYGON.getCode()));
                String identifier = sourceCrs == null ? null : CRS.lookupIdentifier(sourceCrs, true);
                result.setSrs(identifier == null ? "EPSG:4326" : identifier);

                long parseStart = System.currentTimeMillis();
                long parsedCount = 0;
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
                        if (DATA_TYPE_RIVER.equals(normalizedDataType)) {
                            parseRiverFeature(feature, geometry, result);
                        } else if (isPoint) {
                            parsePointFeature(feature, (Point) geometry, result);
                        } else if (isLine) {
                            parseLineFeature(feature, geometry, result);
                        } else {
                            parseEnterpriseFeature(feature, geometry, result);
                        }
                        parsedCount++;
                        if (parsedCount % PARSE_PROGRESS_INTERVAL == 0) {
                            log.info("【ShpFileParser.parse】SHP 解析进度: 已解析 {} 条", parsedCount);
                        }
                    }
                }
                // 河道逐要素入库（重名加序号区分，无名自动命名），线/面几何通用
                if (DATA_TYPE_RIVER.equals(normalizedDataType)) {
                    aggregateRiverFeatures(result);
                }
                // 排水户同名多面聚合为一条（几何合并为 GeometryCollection）
                if (isPolygon && DATA_TYPE_ENTERPRISE.equals(normalizedDataType)) {
                    aggregateEnterpriseFeatures(result);
                }
                log.info("【ShpFileParser.parse】SHP 解析完成: 共 {} 条{}, 耗时 {}ms (跳过空几何 {}, 缺编码 {})",
                    parsedCount, resolveDataTypeLabel(normalizedDataType, isPoint, isLine),
                    System.currentTimeMillis() - parseStart,
                    result.skippedNoGeometry, result.skippedNoCode);
                return result;
            } finally {
                store.dispose();
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("SHP 文件解析失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            FileUtil.del(tempDir.toFile());
        }
    }

    /**
     * 归一化数据类型（大小写不敏感），非法值直接报错。
     *
     * @param dataType 数据类型入参
     * @return 归一化后的数据类型
     */
    private static String normalizeDataType(String dataType) {
        String normalized = dataType == null ? "" : dataType.trim().toLowerCase(Locale.ROOT);
        if (!DATA_TYPE_POINT.equals(normalized) && !DATA_TYPE_PIPELINE.equals(normalized)
            && !DATA_TYPE_RIVER.equals(normalized) && !DATA_TYPE_ENTERPRISE.equals(normalized)) {
            throw new ServiceException("数据类型不合法，必须为 point(管点)、pipeline(管网)、river(河道)或 enterprise(排水户)");
        }
        return normalized;
    }

    /**
     * 解析日志用的数据类型展示名。
     *
     * @param dataType 归一化后的数据类型
     * @param isPoint  文件几何是否为点
     * @param isLine   文件几何是否为线
     * @return 数据类型展示名
     */
    private static String resolveDataTypeLabel(String dataType, boolean isPoint, boolean isLine) {
        if (DATA_TYPE_POINT.equals(dataType)) {
            return "管点";
        }
        if (DATA_TYPE_PIPELINE.equals(dataType)) {
            return "管线";
        }
        if (DATA_TYPE_RIVER.equals(dataType)) {
            return isLine ? "河道中心线" : "河道图斑";
        }
        return "排水户";
    }

    /**
     * 校验数据类型与文件几何类型一致，不一致直接报错。
     *
     * <p>河道同时支持线（中心线）与面（水域图斑）两种几何，其余数据类型保持单一几何约束。</p>
     *
     * @param dataType  归一化后的数据类型
     * @param isPoint   文件几何是否为点
     * @param isLine    文件几何是否为线
     * @param isPolygon 文件几何是否为面
     */
    private static void validateDataTypeMatchesGeometry(String dataType, boolean isPoint, boolean isLine,
                                                         boolean isPolygon) {
        boolean mismatch = (DATA_TYPE_POINT.equals(dataType) && !isPoint)
            || (DATA_TYPE_PIPELINE.equals(dataType) && !isLine)
            || (DATA_TYPE_RIVER.equals(dataType) && !isPolygon && !isLine)
            || (DATA_TYPE_ENTERPRISE.equals(dataType) && !isPolygon);
        if (mismatch) {
            String actual = isPoint ? "点(Point)" : (isLine ? "线(LineString)" : "面(Polygon)");
            String expected = DATA_TYPE_POINT.equals(dataType) ? "管点(point)"
                : (DATA_TYPE_PIPELINE.equals(dataType) ? "管网(pipeline)"
                : (DATA_TYPE_RIVER.equals(dataType) ? "河道(river)" : "排水户(enterprise)"));
            throw new ServiceException("数据类型与文件几何类型不匹配：数据类型选择了 " + expected + "，但文件几何为 " + actual);
        }
    }

    /**
     * 递归查找 .shp 文件，多于一个视为多图层混装直接拒绝。
     *
     * @param dir 解压后的目录
     * @return 唯一的 .shp 文件，未找到返回 null
     * @throws IOException 目录遍历异常
     * @throws ServiceException 包含多个 .shp 文件（多图层混装）
     */
    private static File findShpFile(File dir) throws IOException {
        List<Path> shpFiles;
        try (Stream<Path> paths = Files.walk(dir.toPath())) {
            shpFiles = paths.filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".shp"))
                .toList();
        }
        if (shpFiles.size() > 1) {
            String fileNames = shpFiles.stream()
                .limit(5)
                .map(path -> path.getFileName().toString())
                .collect(Collectors.joining("，"));
            throw new ServiceException("ZIP 中包含 " + shpFiles.size()
                + " 个 .shp 文件，请分层打包后逐个上传（" + fileNames + "）");
        }
        return shpFiles.isEmpty() ? null : shpFiles.get(0).toFile();
    }

    /**
     * 打开 Shapefile DataStore，DBF 字符集优先取 .cst（GeoServer 导出）或 .cpg 声明，默认 UTF-8。
     *
     * @param shpFile .shp 文件
     * @return Shapefile DataStore
     * @throws IOException 打开异常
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
     *
     * @param shpFile .shp 文件
     * @return 字符集名称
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
     *
     * @param feature 要素
     * @param point   WGS84 几何
     * @param result  解析结果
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
        String rawName = firstText(feature, NODE_NAME_ALIASES);
        node.setPipelineNodeName(StringUtils.defaultIfBlank(rawName,
            StringUtils.defaultIfBlank(rawType, nodeCode)));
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
     *
     * @param feature  要素
     * @param geometry WGS84 几何
     * @param result   解析结果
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
     * 解析河道要素：先收集图斑（名称/备注/几何），迭代结束后统一逐斑编号入库。
     *
     * @param feature  要素
     * @param geometry 面几何
     * @param result   解析结果
     */
    private static void parseRiverFeature(SimpleFeature feature, Geometry geometry, ParseResult result) {
        String riverName = firstText(feature, RIVER_NAME_ALIASES);
        String remark = firstText(feature, RIVER_REMARK_ALIASES);
        result.riverParts.add(new RiverPart(riverName, remark, geometry));
    }

    /**
     * 解析排水户要素：先收集原始要素（名称/地址/标签/关联字段/几何），迭代结束后同名聚合入库。
     *
     * @param feature 要素
     * @param geometry WGS84 面几何
     * @param result  解析结果
     */
    private static void parseEnterpriseFeature(SimpleFeature feature, Geometry geometry, ParseResult result) {
        String name = firstText(feature, ENTERPRISE_NAME_ALIASES);
        if (name == null) {
            result.skippedNoCode++;
            return;
        }
        result.enterpriseRawParts.add(new EnterpriseRawPart(
            name,
            firstText(feature, ENTERPRISE_ADDR_ALIASES),
            firstText(feature, ENTERPRISE_STD_TAG_ALIASES),
            firstText(feature, ENTERPRISE_RELATED_RIVER_ALIASES),
            firstText(feature, ENTERPRISE_RELATED_STATION_ALIASES),
            geometry));
    }

    /**
     * 聚合排水户要素：同名多面合并为 GeometryCollection（与既有 GeoJSON 边界导入口径一致），
     * 合并后质心作为经纬度，几何转边界 JSON。
     *
     * @param result 解析结果
     */
    private static void aggregateEnterpriseFeatures(ParseResult result) {
        GeometryJSON geometryJson = new GeometryJSON(6);
        Map<String, List<EnterpriseRawPart>> partsByName = new LinkedHashMap<>();
        for (EnterpriseRawPart part : result.enterpriseRawParts) {
            partsByName.computeIfAbsent(part.name(), key -> new ArrayList<>()).add(part);
        }
        for (Map.Entry<String, List<EnterpriseRawPart>> entry : partsByName.entrySet()) {
            List<EnterpriseRawPart> parts = entry.getValue();
            EnterpriseRawPart first = parts.getFirst();
            Geometry merged = parts.size() == 1
                ? first.geometry()
                : new GeometryFactory().createGeometryCollection(
                    parts.stream().map(EnterpriseRawPart::geometry).toArray(Geometry[]::new));
            Point centroid = merged.getCentroid();
            result.enterpriseParts.add(new EnterprisePart(
                entry.getKey(),
                first.address(),
                first.stdTag(),
                first.relatedRiverName(),
                first.relatedStationName(),
                geometryJson.toString(merged),
                roundCoordinate(centroid.getX()),
                roundCoordinate(centroid.getY())));
        }
        result.enterpriseRawParts.clear();
    }

    /**
     * 经纬度保留6位小数（与库表 double(10,6) 精度对齐）。
     *
     * @param value 原始坐标值
     * @return 保留6位小数的坐标值
     */
    private static Double roundCoordinate(double value) {
        return Double.isNaN(value) || Double.isInfinite(value) ? null : Math.round(value * 1_000_000D) / 1_000_000D;
    }

    /**
     * 聚合河道图斑：每个图斑独立一条河道（边界保持要素自身几何），重名图斑加序号区分，无名图斑自动命名。
     *
     * @param result 解析结果
     */
    private static void aggregateRiverFeatures(ParseResult result) {
        Map<String, Integer> nameCounts = new HashMap<>();
        for (RiverPart part : result.riverParts) {
            if (part.name() != null) {
                nameCounts.merge(part.name(), 1, Integer::sum);
            }
        }
        Map<String, Integer> nameSequences = new HashMap<>();
        GeometryJSON geometryJson = new GeometryJSON(6);
        int unnamedIndex = 0;
        for (RiverPart part : result.riverParts) {
            String name;
            if (part.name() == null) {
                unnamedIndex++;
                name = UNNAMED_RIVER_PREFIX + unnamedIndex;
            } else if (nameCounts.get(part.name()) > 1) {
                int sequence = nameSequences.merge(part.name(), 1, Integer::sum);
                name = part.name() + "-" + sequence;
            } else {
                name = part.name();
            }
            result.rivers.add(buildRiver(name, part, geometryJson));
        }
        result.riverParts.clear();
    }

    /**
     * 构建河道实体：边界 GeoJSON（WGS84）＋ 测地量算值。
     *
     * <p>面几何（水域图斑）记录测地面积（平方米），线几何（河道中心线）记录测地长度（米）。</p>
     *
     * @param name         河道名称
     * @param part         图斑（单要素）
     * @param geometryJson GeoJSON 序列化器
     * @return 河道实体（未设置 deptId/status）
     */
    private static GisRiver buildRiver(String name, RiverPart part, GeometryJSON geometryJson) {
        GisRiver river = new GisRiver();
        river.setRiverId(IdUtil.getSnowflakeNextId());
        river.setRiverName(name);
        river.setBoundaryJson(geometryJson.toString(part.geometry()));
        if (part.geometry() instanceof LineString || part.geometry() instanceof MultiLineString) {
            river.setLength(round1(geodesicLengthMeters(part.geometry())));
        } else {
            river.setBasinArea(round1(geodesicAreaMeters(part.geometry())));
        }
        river.setRemark(part.remark());
        return river;
    }

    /**
     * 收集几何中的全部 Polygon（含 MultiPolygon 展开）。
     *
     * @param geometry 几何
     * @param polygons 收集结果
     */
    private static void collectPolygons(Geometry geometry, List<Polygon> polygons) {
        if (geometry instanceof Polygon polygon) {
            polygons.add(polygon);
        } else if (geometry instanceof MultiPolygon multi) {
            for (int i = 0; i < multi.getNumGeometries(); i++) {
                polygons.add((Polygon) multi.getGeometryN(i));
            }
        }
    }

    /**
     * 计算面几何的测地面积（平方米，球面盈余法，外环减内环）。
     *
     * @param geometry 面几何
     * @return 面积（平方米）
     */
    private static double geodesicAreaMeters(Geometry geometry) {
        List<Polygon> polygons = new ArrayList<>();
        collectPolygons(geometry, polygons);
        double total = 0D;
        for (Polygon polygon : polygons) {
            total += ringAreaMeters(polygon.getExteriorRing().getCoordinates());
            for (int i = 0; i < polygon.getNumInteriorRing(); i++) {
                total -= ringAreaMeters(polygon.getInteriorRingN(i).getCoordinates());
            }
        }
        return Math.abs(total);
    }

    /**
     * 计算球面环面积（平方米）。
     *
     * @param ring 闭合环坐标
     * @return 面积（平方米）
     */
    private static double ringAreaMeters(Coordinate[] ring) {
        if (ring == null || ring.length < 4) {
            return 0D;
        }
        double total = 0D;
        for (int i = 0; i < ring.length - 1; i++) {
            double lon1 = Math.toRadians(ring[i].x);
            double lat1 = Math.toRadians(ring[i].y);
            double lon2 = Math.toRadians(ring[i + 1].x);
            double lat2 = Math.toRadians(ring[i + 1].y);
            total += (lon2 - lon1) * (2 + Math.sin(lat1) + Math.sin(lat2));
        }
        return Math.abs(total) * EARTH_RADIUS_METERS * EARTH_RADIUS_METERS / 2D;
    }

    /**
     * 保留 1 位小数。
     */
    private static Double round1(double value) {
        return Math.round(value * 10D) / 10D;
    }

    /**
     * 河道图斑临时收集项。
     */
    private record RiverPart(String name, String remark, Geometry geometry) {
    }

    /**
     * 排水户原始要素收集项（聚合前）。
     */
    private record EnterpriseRawPart(String name, String address, String stdTag,
                                     String relatedRiverName, String relatedStationName, Geometry geometry) {
    }

    /**
     * 排水户解析结果项（几何已完成转换，关联字段为名称、待导入侧按名称匹配实体）。
     *
     * @param name               排水户名称
     * @param address            排水户地址
     * @param stdTag             标准标签（用于推断排水户类型）
     * @param relatedRiverName   相关河道名称
     * @param relatedStationName 相关检测点名称
     * @param boundaryJson       边界 GeoJSON
     * @param longitude          质心经度
     * @param latitude           质心纬度
     */
    public record EnterprisePart(String name, String address, String stdTag,
                                 String relatedRiverName, String relatedStationName,
                                 String boundaryJson, Double longitude, Double latitude) {
    }

    /**
     * 按起点编号前缀推断管网类型：WS 前缀为污水，其余为雨水。
     *
     * @param startNodeCode 起点编号
     * @return 管网类型编码
     */
    private static String resolvePipelineType(String startNodeCode) {
        return startNodeCode.toUpperCase(Locale.ROOT).startsWith("WS")
            ? GisPipelineTypeEnum.SEWAGE.getCode()
            : GisPipelineTypeEnum.RAIN.getCode();
    }

    /**
     * 节点类型归一：别名表 → 枚举编码 → 枚举中文 → 未映射原文（记告警）。
     *
     * @param raw    原始值
     * @param result 解析结果
     * @return 归一后的编码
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
     *
     * @param raw    原始值
     * @param result 解析结果
     * @return 归一后的编码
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
     *
     * @param raw 原始值
     * @return 归一后的编码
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
     *
     * @param raw 原始值
     * @return 归一后的编码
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
     *
     * @param raw 原始值
     * @return true 表示脏值
     */
    private static boolean isDirtyText(String raw) {
        return StringUtils.isBlank(raw) || DIRTY_TEXT_VALUES.contains(raw);
    }

    /**
     * 数值脏值清洗：null 或 0 视为缺失返回 null。
     *
     * @param value 原始值
     * @return 清洗后的值
     */
    private static Double nonZero(Double value) {
        return value == null || value == 0D ? null : value;
    }

    /**
     * 按别名顺序取第一个非脏文本值。
     *
     * @param feature  要素
     * @param aliases  字段别名
     * @return 字段值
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
     *
     * @param feature 要素
     * @param aliases 字段别名
     * @return 字段值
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
     *
     * @param geometry WGS84 几何
     * @return 长度（米），异常返回 null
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
     *
     * @author Liu Hao
     */
    @Getter
    public static final class ParseResult {

        /**
         * 数据类型：point / pipeline / river / enterprise。
         */
        private String dataType;

        /**
         * 源数据坐标系（如 EPSG:4326）。
         */
        private String srs;

        /**
         * 文件实际几何类型（POINT / LINESTRING / POLYGON）。
         */
        private String geometryType;

        /**
         * 管点实体列表（未设置 deptId/status/regionName）。
         */
        private final List<GisPipelineNode> nodes = new ArrayList<>();

        /**
         * 管线实体列表（未设置 deptId/status/regionName）。
         */
        private final List<GisPipeline> pipelines = new ArrayList<>();

        /**
         * 河道实体列表（每图斑一条，未设置 deptId/status）。
         */
        private final List<GisRiver> rivers = new ArrayList<>();

        /**
         * 排水户解析结果列表（同名已聚合，未匹配库内实体、未写关联关系）。
         */
        private final List<EnterprisePart> enterpriseParts = new ArrayList<>();

        /**
         * 排水户原始要素临时收集项（聚合前）。
         */
        private final List<EnterpriseRawPart> enterpriseRawParts = new ArrayList<>();

        /**
         * 河道图斑临时收集项（聚合前）。
         */
        private final List<RiverPart> riverParts = new ArrayList<>();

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
         * 设置数据类型（仅解析器内部使用）。
         *
         * @param dataType point / pipeline
         */
        private void setDataType(String dataType) {
            this.dataType = dataType;
        }

        /**
         * 设置源数据坐标系（仅解析器内部使用）。
         *
         * @param srs 坐标系标识
         */
        private void setSrs(String srs) {
            this.srs = srs;
        }

        /**
         * 设置文件实际几何类型（仅解析器内部使用）。
         *
         * @param geometryType POINT / LINESTRING / POLYGON
         */
        private void setGeometryType(String geometryType) {
            this.geometryType = geometryType;
        }

        /**
         * 添加告警（自动去重）。
         *
         * @param warning 告警信息
         */
        void addWarning(String warning) {
            warnings.add(warning);
        }
    }
}
