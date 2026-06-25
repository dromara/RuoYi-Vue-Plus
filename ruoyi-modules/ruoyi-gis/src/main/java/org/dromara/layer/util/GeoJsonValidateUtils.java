package org.dromara.layer.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.layer.enums.GisGeometryType;

/**
 * GeoJSON 基础校验工具。
 *
 * @author gssong
 */
public final class GeoJsonValidateUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private GeoJsonValidateUtils() {
    }

    public static void validateFeatureCollection(String geoJson, String geometryType) {
        if (StringUtils.isBlank(geoJson)) {
            throw new ServiceException("GeoJSON内容不能为空");
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(geoJson);
            if (!"FeatureCollection".equals(root.path("type").asText())) {
                throw new ServiceException("GeoJSON根节点type必须为FeatureCollection");
            }
            JsonNode features = root.path("features");
            if (!features.isArray()) {
                throw new ServiceException("GeoJSON features必须为数组");
            }
            String expected = GisGeometryType.of(geometryType).getGeoJsonType();
            for (JsonNode feature : features) {
                if (!"Feature".equals(feature.path("type").asText())) {
                    throw new ServiceException("GeoJSON features元素type必须为Feature");
                }
                JsonNode geometry = feature.path("geometry");
                if (geometry.isMissingNode() || geometry.isNull()) {
                    throw new ServiceException("GeoJSON Feature geometry不能为空");
                }
                String actual = geometry.path("type").asText();
                if (!expected.equals(actual)) {
                    throw new ServiceException("GeoJSON几何类型不匹配，期望" + expected + "，实际" + actual);
                }
                if (geometry.path("coordinates").isMissingNode()) {
                    throw new ServiceException("GeoJSON geometry.coordinates不能为空");
                }
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("GeoJSON格式不合法: " + e.getMessage());
        }
    }

}
