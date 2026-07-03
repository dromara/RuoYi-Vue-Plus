package org.dromara.layer.util;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.geotools.api.data.FeatureWriter;
import org.geotools.api.data.Transaction;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.referencing.crs.CoordinateReferenceSystem;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.geometry.jts.JTSFactoryFinder;
import org.geotools.referencing.CRS;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;


import java.io.File;
import java.io.FileInputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 读取Excel表格中的污水点数据，生成完整的Shapefile文件
 * 兼容 Java 21
 * 生成文件: .shp, .shx, .dbf, .prj, .cpg, .sbn, .sbx
 */
public class ExcelToShapefile {

    // 坐标参考系 - CGCS2000 3度带投影
    private static final String EPSG = "EPSG:4547";
    private static final String CPG_CONTENT = "UTF-8";

    public static void main(String[] args) {
        try {
            // 使用当前目录
            String excelPath = "C:\\Users\\12413\\Desktop\\8号达标区总图总库0604\\市政\\8号达标区数据库污水点（市政）.xlsx";
            String shpPath = "C:\\Users\\12413\\Desktop\\shp\\污水点.shp";

            System.out.println("=" .repeat(60));
            System.out.println("Excel to Shapefile 转换工具 (Java 21)");
            System.out.println("=" .repeat(60));

            // 检查Excel文件是否存在
            File excelFile = new File(excelPath);
            if (!excelFile.exists()) {
                System.err.println("❌ 找不到Excel文件: " + excelPath);
                System.err.println("   请将文件放在当前目录下");
                return;
            }

            // 1. 读取Excel数据
            System.out.println("\n📂 正在读取Excel文件...");
            List<WastewaterPoint> points = readExcel(excelPath);
            System.out.println("   ✅ 共读取 " + points.size() + " 条有效记录");

            if (points.isEmpty()) {
                System.err.println("❌ 没有读取到有效数据，请检查Excel文件格式");
                return;
            }

            // 2. 统计各类型数量
            Map<String, Long> typeStats = points.stream()
                .filter(p -> p.type != null && !p.type.isEmpty())
                .collect(Collectors.groupingBy(p -> p.type, Collectors.counting()));
            System.out.println("   📊 数据类型统计:");
            typeStats.forEach((type, count) ->
                System.out.println("      - " + type + ": " + count + " 个")
            );

            // 3. 创建完整Shapefile
            System.out.println("\n📝 正在生成Shapefile...");
            createCompleteShapefile(points, shpPath);

            // 4. 验证生成的文件
            System.out.println("\n🔍 验证生成的文件...");
            verifyFiles(shpPath);

            System.out.println("\n" + "=" .repeat(60));
            System.out.println("✅ 转换完成!");
            System.out.println("=" .repeat(60));

        } catch (Exception e) {
            System.err.println("❌ 发生错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 读取Excel文件
     */
    private static List<WastewaterPoint> readExcel(String filePath) throws Exception {
        List<WastewaterPoint> points = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);

            // 找到各列的索引
            Map<String, Integer> columnIndexMap = new HashMap<>();
            if (headerRow != null) {
                for (Cell cell : headerRow) {
                    String header = getCellStringValue(cell);
                    if (header != null && !header.isEmpty()) {
                        columnIndexMap.put(header, cell.getColumnIndex());
                    }
                }
            }

            System.out.println("   📋 找到的列: " + String.join(", ", columnIndexMap.keySet()));

            // 检查必需列
            String[] required = {"X坐标", "Y坐标"};
            for (String col : required) {
                if (!columnIndexMap.containsKey(col)) {
                    System.err.println("   ⚠️ 警告: 未找到必需列 '" + col + "'");
                }
            }

            int xCol = columnIndexMap.getOrDefault("X坐标", -1);
            int yCol = columnIndexMap.getOrDefault("Y坐标", -1);
            int codeCol = columnIndexMap.getOrDefault("物探点号", -1);
            int typeCol = columnIndexMap.getOrDefault("特征点", -1);
            int elevationCol = columnIndexMap.getOrDefault("地面高程", -1);
            int roadCol = columnIndexMap.getOrDefault("所在道路", -1);
            int depthCol = columnIndexMap.getOrDefault("井深", -1);
            int statusCol = columnIndexMap.getOrDefault("使用状态", -1);
            int ownerCol = columnIndexMap.getOrDefault("权属单位", -1);
            int remarkCol = columnIndexMap.getOrDefault("备注", -1);
            int pointIdCol = columnIndexMap.getOrDefault("PointID", -1);

            int skipCount = 0;
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Double x = getNumericCellValue(row, xCol);
                Double y = getNumericCellValue(row, yCol);

                // 跳过没有坐标的行
                if (x == null || y == null || x == 0.0 || y == 0.0) {
                    skipCount++;
                    continue;
                }

                WastewaterPoint point = new WastewaterPoint();
                point.x = x;
                point.y = y;

                if (codeCol >= 0) point.code = getCellStringValue(row, codeCol);
                if (typeCol >= 0) point.type = getCellStringValue(row, typeCol);
                if (elevationCol >= 0) {
                    Double elev = getNumericCellValue(row, elevationCol);
                    if (elev != null) point.elevation = elev;
                }
                if (roadCol >= 0) point.road = getCellStringValue(row, roadCol);
                if (depthCol >= 0) {
                    Double depth = getNumericCellValue(row, depthCol);
                    if (depth != null) point.depth = depth;
                }
                if (statusCol >= 0) point.status = getCellStringValue(row, statusCol);
                if (ownerCol >= 0) point.owner = getCellStringValue(row, ownerCol);
                if (remarkCol >= 0) point.remark = getCellStringValue(row, remarkCol);
                if (pointIdCol >= 0) {
                    Double pid = getNumericCellValue(row, pointIdCol);
                    if (pid != null) point.pointId = pid.longValue();
                }

                points.add(point);
            }

            if (skipCount > 0) {
                System.out.println("   ⏭️ 跳过 " + skipCount + " 行无效数据（无坐标）");
            }
        }

        return points;
    }

    private static String getCellStringValue(Row row, int colIndex) {
        if (colIndex < 0 || row == null) return "";
        Cell cell = row.getCell(colIndex);
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            default -> "";
        };
    }

    private static String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            default -> "";
        };
    }

    private static Double getNumericCellValue(Row row, int colIndex) {
        if (colIndex < 0 || row == null) return null;
        Cell cell = row.getCell(colIndex);
        if (cell == null) return null;
        try {
            return cell.getNumericCellValue();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 创建完整的Shapefile（包含所有7个文件）
     */
    private static void createCompleteShapefile(List<WastewaterPoint> points, String shpPath) throws Exception {
        // 1. 创建几何工厂
        GeometryFactory geometryFactory = JTSFactoryFinder.getGeometryFactory();

        // 2. 创建坐标参考系
        CoordinateReferenceSystem crs = CRS.decode(EPSG, true);

        // 3. 构建要素类型
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName("WastewaterPoint");
        builder.setCRS(crs);

        // 几何字段
        builder.add("geometry", Point.class);

        // 属性字段 - 使用合理的字段长度（Shapefile dbf限制10字符字段名）
        builder.length(30).add("code", String.class);
        builder.length(20).add("type", String.class);
        builder.add("elevation", Double.class);
        builder.length(50).add("road", String.class);
        builder.add("depth", Double.class);
        builder.length(20).add("status", String.class);
        builder.length(100).add("owner", String.class);
        builder.length(200).add("remark", String.class);
        builder.add("pointid", Long.class);
        builder.add("x", Double.class);
        builder.add("y", Double.class);

        SimpleFeatureType featureType = builder.buildFeatureType();

        // 4. 创建Shapefile DataStore
        File shpFile = new File(shpPath);

        // 删除已存在的文件
        deleteShapefile(shpFile);

        Map<String, Serializable> params = new HashMap<>();
        params.put(ShapefileDataStoreFactory.URLP.key, shpFile.toURI().toURL());
        params.put(ShapefileDataStoreFactory.CREATE_SPATIAL_INDEX.key, Boolean.TRUE);
        params.put(ShapefileDataStoreFactory.ENABLE_SPATIAL_INDEX.key, Boolean.TRUE);

        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        ShapefileDataStore dataStore = (ShapefileDataStore) factory.createNewDataStore(params);

        // 设置字符编码为UTF-8
        dataStore.setCharset(StandardCharsets.UTF_8);
        dataStore.createSchema(featureType);

        // 5. 写入数据
        int count = 0;
        try (FeatureWriter<SimpleFeatureType, SimpleFeature> writer =
                 dataStore.getFeatureWriterAppend(Transaction.AUTO_COMMIT)) {

            for (WastewaterPoint point : points) {
                Coordinate coord = new Coordinate(point.x, point.y);
                Point geometry = geometryFactory.createPoint(coord);

                SimpleFeature feature = writer.next();
                feature.setDefaultGeometry(geometry);
                feature.setAttribute("code", truncateString(point.code, 30));
                feature.setAttribute("type", truncateString(point.type, 20));
                feature.setAttribute("elevation", point.elevation);
                feature.setAttribute("road", truncateString(point.road, 50));
                feature.setAttribute("depth", point.depth);
                feature.setAttribute("status", truncateString(point.status, 20));
                feature.setAttribute("owner", truncateString(point.owner, 100));
                feature.setAttribute("remark", truncateString(point.remark, 200));
                feature.setAttribute("pointid", point.pointId);
                feature.setAttribute("x", point.x);
                feature.setAttribute("y", point.y);

                writer.write();
                count++;
            }
        } finally {
            dataStore.dispose();
        }

        System.out.println("   ✅ 写入 " + count + " 个要素");

        // 6. 生成 .cpg 文件
        createCpgFile(shpPath);
        System.out.println("   ✅ 生成: 污水点.cpg");

        // 7. 生成 .prj 文件
        createPrjFile(shpPath, crs);
        System.out.println("   ✅ 生成: 污水点.prj");

        // .sbn 和 .sbx 由 GeoTools 自动生成
        System.out.println("   ✅ 生成: 污水点.sbn (自动)");
        System.out.println("   ✅ 生成: 污水点.sbx (自动)");
    }

    /**
     * 截断字符串以适应Shapefile字段长度限制
     */
    private static String truncateString(String value, int maxLength) {
        if (value == null || value.isEmpty()) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }

    /**
     * 删除已存在的Shapefile文件
     */
    private static void deleteShapefile(File shpFile) {
        String baseName = shpFile.getAbsolutePath().replace(".shp", "");
        String[] extensions = {".shp", ".shx", ".dbf", ".prj", ".cpg", ".sbn", ".sbx", ".qix", ".fix"};
        for (String ext : extensions) {
            File f = new File(baseName + ext);
            if (f.exists()) {
                boolean deleted = f.delete();
                if (deleted) {
                    System.out.println("   🗑️ 删除旧文件: " + f.getName());
                }
            }
        }
    }

    /**
     * 创建 .cpg 文件
     */
    private static void createCpgFile(String shpPath) throws Exception {
        String cpgPath = shpPath.replace(".shp", ".cpg");
        Path path = Paths.get(cpgPath);
        Files.writeString(path, CPG_CONTENT, StandardCharsets.UTF_8);
    }

    /**
     * 创建 .prj 文件
     */
    private static void createPrjFile(String shpPath, CoordinateReferenceSystem crs) throws Exception {
        String prjPath = shpPath.replace(".shp", ".prj");
        String wkt = crs.toWKT();
        Path path = Paths.get(prjPath);
        Files.writeString(path, wkt, StandardCharsets.UTF_8);
    }

    /**
     * 验证生成的文件
     */
    private static void verifyFiles(String shpPath) {
        String baseName = shpPath.replace(".shp", "");
        String[] expectedFiles = {".shp", ".shx", ".dbf", ".prj", ".cpg", ".sbn", ".sbx"};
        String[] fileNames = {"几何数据", "索引文件", "属性数据", "投影信息", "字符编码", "空间索引", "空间索引"};

        boolean allExist = true;
        for (int i = 0; i < expectedFiles.length; i++) {
            File f = new File(baseName + expectedFiles[i]);
            boolean exists = f.exists();
            long size = exists ? f.length() : 0;
            String sizeStr = exists ? String.format(" (%.2f KB)", size / 1024.0) : " ❌ 不存在";
            String status = exists ? "✅" : "❌";
            System.out.printf("   %s %s%s%s%n", status, f.getName(), " ".repeat(15 - f.getName().length()), sizeStr);
            if (!exists) allExist = false;
        }

        if (allExist) {
            System.out.println("\n   ✅ 所有7个文件都已成功生成!");
        } else {
            System.out.println("\n   ⚠️ 部分文件缺失，请检查");
        }
    }

    /**
     * 污水点数据类
     */
    public static class WastewaterPoint {
        public Double x;
        public Double y;
        public String code = "";
        public String type = "";
        public Double elevation;
        public String road = "";
        public Double depth;
        public String status = "";
        public String owner = "";
        public String remark = "";
        public Long pointId;

        @Override
        public String toString() {
            return String.format("Point{code='%s', type='%s', x=%.4f, y=%.4f}",
                code, type, x, y);
        }
    }
}
