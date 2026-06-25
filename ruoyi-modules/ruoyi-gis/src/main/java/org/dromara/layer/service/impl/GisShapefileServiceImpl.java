package org.dromara.layer.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.enums.GisGeometryType;
import org.dromara.layer.service.IGisShapefileService;
import org.geotools.api.data.FeatureWriter;
import org.geotools.api.data.Transaction;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.data.DefaultTransaction;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.shapefile.ShapefileDataStoreFactory;
import org.geotools.feature.FeatureIterator;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.geojson.feature.FeatureJSON;
import org.geotools.referencing.crs.DefaultGeographicCRS;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Shapefile 转换服务实现。
 *
 * @author gssong
 */
@Service
public class GisShapefileServiceImpl implements IGisShapefileService {

    /**
     * 将源 GeoJSON 转换为 Shapefile 发布文件。
     *
     * @param layer 图层配置
     * @param geoJsonPath 源 GeoJSON 物理路径
     */
    @Override
    public void convert(GisLayer layer, Path geoJsonPath) {
        Path shpPath = Path.of(layer.getPublishShpPath());
        try {
            Files.createDirectories(shpPath.getParent());
            cleanupOldFiles(shpPath);
            SimpleFeatureType featureType = buildFeatureType(layer);
            ShapefileDataStore dataStore = createDataStore(shpPath, featureType);
            writeFeatures(geoJsonPath, dataStore);
            dataStore.dispose();
        } catch (Exception e) {
            throw new ServiceException("GeoJSON转换Shapefile失败: " + e.getMessage());
        }
    }

    /**
     * 创建 Shapefile 数据存储。
     *
     * @param shpPath shp 文件路径
     * @param featureType 要素类型定义
     * @return Shapefile 数据存储
     * @throws Exception 创建失败时抛出
     */
    private ShapefileDataStore createDataStore(Path shpPath, SimpleFeatureType featureType) throws Exception {
        ShapefileDataStoreFactory factory = new ShapefileDataStoreFactory();
        Map<String, Serializable> params = new HashMap<>();
        params.put("url", shpPath.toUri().toURL());
        params.put("create spatial index", Boolean.TRUE);
        ShapefileDataStore dataStore = (ShapefileDataStore) factory.createNewDataStore(params);
        dataStore.setCharset(StandardCharsets.UTF_8);
        dataStore.createSchema(featureType);
        return dataStore;
    }

    /**
     * 将 GeoJSON 要素写入 Shapefile。
     *
     * @param geoJsonPath GeoJSON 文件路径
     * @param dataStore Shapefile 数据存储
     * @throws Exception 写入失败时抛出
     */
    private void writeFeatures(Path geoJsonPath, ShapefileDataStore dataStore) throws Exception {
        FeatureJSON featureJSON = new FeatureJSON();
        try (InputStream inputStream = Files.newInputStream(geoJsonPath)) {
            var featureCollection = featureJSON.readFeatureCollection(inputStream);
            Transaction transaction = new DefaultTransaction("create");
            String typeName = dataStore.getTypeNames()[0];
            try (FeatureWriter<SimpleFeatureType, SimpleFeature> writer =
                     dataStore.getFeatureWriterAppend(typeName, transaction);
                 FeatureIterator<?> iterator = featureCollection.features()) {
                while (iterator.hasNext()) {
                    SimpleFeature source = (SimpleFeature) iterator.next();
                    SimpleFeature target = writer.next();
                    target.setDefaultGeometry(source.getDefaultGeometry());
                    target.setAttribute("biz_id", value(source, "id"));
                    target.setAttribute("name", value(source, "name"));
                    target.setAttribute("biz_type", value(source, "type"));
                    target.setAttribute("level", value(source, "level"));
                    target.setAttribute("remark", value(source, "remark"));
                    writer.write();
                }
                transaction.commit();
            } catch (Exception e) {
                transaction.rollback();
                throw e;
            } finally {
                transaction.close();
            }
        }
    }

    /**
     * 读取 GeoJSON Feature 属性值。
     *
     * @param feature 要素
     * @param name 属性名
     * @return 属性字符串值
     */
    private String value(SimpleFeature feature, String name) {
        Object value = feature.getAttribute(name);
        if (value == null) {
            value = feature.getProperty(name) == null ? null : feature.getProperty(name).getValue();
        }
        return value == null ? null : value.toString();
    }

    /**
     * 根据图层几何类型构建 Shapefile schema。
     *
     * @param layer 图层配置
     * @return 要素类型定义
     */
    private SimpleFeatureType buildFeatureType(GisLayer layer) {
        Class<?> geomClass = GisGeometryType.of(layer.getGeometryType()).getGeometryClass();
        SimpleFeatureTypeBuilder builder = new SimpleFeatureTypeBuilder();
        builder.setName(layer.getLayerCode());
        builder.setCRS(DefaultGeographicCRS.WGS84);
        builder.add("the_geom", geomClass);
        builder.add("biz_id", String.class);
        builder.add("name", String.class);
        builder.add("biz_type", String.class);
        builder.add("level", String.class);
        builder.add("remark", String.class);
        return builder.buildFeatureType();
    }

    /**
     * 清理旧的 Shapefile 文件组。
     *
     * @param shpPath shp 文件路径
     * @throws Exception 删除失败时抛出
     */
    private void cleanupOldFiles(Path shpPath) throws Exception {
        String baseName = shpPath.getFileName().toString().replaceFirst("\\.shp$", "");
        String[] suffixes = {".shp", ".shx", ".dbf", ".prj", ".fix", ".qix"};
        for (String suffix : suffixes) {
            Files.deleteIfExists(shpPath.resolveSibling(baseName + suffix));
        }
    }
}
