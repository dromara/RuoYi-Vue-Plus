package org.dromara.gis;

import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS地图图层配置下线策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapPolicyTest {

    @Test
    void oldMapLayerConfigAndFavoriteAreRemovedAndLayerPreferenceTableRemains() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).doesNotContain("create table gis_map_layer_config");
        assertThat(sql).doesNotContain("insert into gis_map_layer_config");
        assertThat(sql).contains("create table gis_user_layer_preference");
        assertThat(sql).contains("comment = 'GIS用户图层偏好表'");
        assertThat(sql).doesNotContain("create table gis_map_favorite");
        assertThat(sql).doesNotContain("uk_gis_map_favorite");
    }

    @Test
    void onlyMapQueryMenuIsRetainedAndOldMapPreferenceFavoritePermissionsAreRemoved() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("gisControl/home/index");
        assertThat(sql).contains("gisControl/map-popup-simulator/index");
        assertThat(sql).contains("地图弹窗模拟");
        assertThat(sql).contains("gis:map:query");
        assertThat(sql).doesNotContain("gis:map:preference");
        assertThat(sql).doesNotContain("gis:map:favorite");
        assertThat(sql).doesNotContain("gisControl/map-layer/index");
        assertThat(sql).contains("gis:layer:preference");
        assertThat(sql).doesNotContain("gis:layer:favorite");
    }

    @Test
    void reusedMapBizTypeEnumExposesRequiredCodes() {
        assertThat(GisMapBizTypeEnum.ENTERPRISE.getCode()).isEqualTo("ENTERPRISE");
        assertThat(GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()).isEqualTo("monitor_device");
    }

    @Test
    void retainedPreferenceEntityUsesLayerFields() {
        assertThat(GisUserLayerPreference.class.getName()).endsWith("GisUserLayerPreference");
        assertThat(GisUserLayerPreference.class.getDeclaredFields())
            .anyMatch(field -> field.getName().equals("userId") && field.getType().equals(Long.class))
            .anyMatch(field -> field.getName().equals("visible") && field.getType().equals(String.class));
    }

    @Test
    void mapControllerRetainsOnlySearchAndPopupSupportEndpoints() {
        assertThat(GisMapController.class.getDeclaredMethods())
            .extracting("name")
            .contains("search", "featureDetail", "relations", "nearby")
            .doesNotContain("config", "layers", "layerData", "favoriteList", "addFavorite", "deleteFavorites", "layerPreference");
        assertThatThrownBy(() -> GisMapController.class.getDeclaredMethod("layerPreference", GisMapLayerPreferenceBo.class))
            .isInstanceOf(NoSuchMethodException.class);
    }

    @Test
    void mapControllerRetainedEndpointsUseMapQueryPermission() throws Exception {
        Method search = GisMapController.class.getDeclaredMethod("search", org.dromara.gis.domain.bo.GisMapSearchBo.class);
        Method featureDetail = GisMapController.class.getDeclaredMethod("featureDetail", org.dromara.gis.domain.bo.GisMapFeatureDetailBo.class);
        Method relations = GisMapController.class.getDeclaredMethod("relations", org.dromara.gis.domain.bo.GisMapRelationBo.class);
        Method nearby = GisMapController.class.getDeclaredMethod("nearby", org.dromara.gis.domain.bo.GisMapNearbyBo.class);

        assertThat(search.getAnnotation(GetMapping.class).value()).containsExactly("/search");
        assertThat(featureDetail.getAnnotation(GetMapping.class).value()).containsExactly("/feature-detail");
        assertThat(relations.getAnnotation(GetMapping.class).value()).containsExactly("/relations");
        assertThat(nearby.getAnnotation(GetMapping.class).value()).containsExactly("/nearby");
        assertThat(search.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(featureDetail.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(relations.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(nearby.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value()).containsExactly("gis:map:query");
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
