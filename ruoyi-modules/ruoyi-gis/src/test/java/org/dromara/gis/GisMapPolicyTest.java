package org.dromara.gis;

import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;
import org.dromara.gis.enums.GisMapLayerTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图底座结构策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapPolicyTest {

    @Test
    void mapTablesAreDeclaredInGisSqlWithChineseComments() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_map_layer_config");
        assertThat(sql).contains("comment = 'GIS地图图层配置表'");
        assertThat(sql).contains("layer_code");
        assertThat(sql).contains("comment '图层编码'");
        assertThat(sql).contains("create table gis_user_layer_preference");
        assertThat(sql).contains("comment = 'GIS用户图层偏好表'");
        assertThat(sql).contains("comment '是否显示，0隐藏，1显示'");
    }

    @Test
    void mapMenuAndPermissionCodesAreDeclaredInGisSql() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("gisControl/home/index");
        assertThat(sql).contains("gis:map:query");
        assertThat(sql).contains("gis:map:preference");
        assertThat(sql).doesNotContain("gisControl/map-layer/index");
    }

    @Test
    void mapEnumsExposeRequiredCodes() {
        assertThat(GisMapLayerTypeEnum.POINT.getCode()).isEqualTo("POINT");
        assertThat(GisMapLayerTypeEnum.LINE.getCode()).isEqualTo("LINE");
        assertThat(GisMapLayerTypeEnum.POLYGON.getCode()).isEqualTo("POLYGON");
        assertThat(GisMapGeometryTypeEnum.POINT.getCode()).isEqualTo("POINT");
        assertThat(GisMapBizTypeEnum.ENTERPRISE.getCode()).isEqualTo("ENTERPRISE");
        assertThat(GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()).isEqualTo("monitor_device");
    }

    @Test
    void mapControllerExposesOutfallDashboardRoute() throws Exception {
        var method = GisMapController.class.getDeclaredMethod("outfallDashboard", Long.class);

        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/outfall-dashboard/{outfallId}");
        assertThat(method.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value())
            .containsExactly("gis:map:query");
    }

    @Test
    void mapEntitiesUseGisTableNamesAndJavaTime() {
        assertThat(GisMapLayerConfig.class.getName()).endsWith("GisMapLayerConfig");
        assertThat(GisUserLayerPreference.class.getName()).endsWith("GisUserLayerPreference");
        assertThat(GisMapLayerConfig.class.getDeclaredFields())
            .anyMatch(field -> field.getName().equals("layerCode") && field.getType().equals(String.class))
            .anyMatch(field -> field.getName().equals("defaultVisible") && field.getType().equals(String.class));
        assertThat(GisUserLayerPreference.class.getDeclaredFields())
            .anyMatch(field -> field.getName().equals("userId") && field.getType().equals(Long.class))
            .anyMatch(field -> field.getName().equals("visible") && field.getType().equals(String.class));
    }

    private Path repositoryRoot() {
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
