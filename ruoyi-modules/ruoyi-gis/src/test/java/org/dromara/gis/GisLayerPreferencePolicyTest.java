package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisLayerController;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.service.IGisLayerService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS图层偏好接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisLayerPreferencePolicyTest {

    @Test
    void layerControllerExposesPublishedLayersWithLayerPermission() throws Exception {
        Method method = GisLayerController.class.getDeclaredMethod("publishedLayers");

        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/published");
        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:list");
    }

    @Test
    void layerControllerExposesPreferenceAndDoesNotExposeFavoriteEndpoints() throws Exception {
        Method preference = GisLayerController.class.getDeclaredMethod("saveLayerPreference", GisMapLayerPreferenceBo.class);

        assertThat(preference.getAnnotation(PostMapping.class).value()).containsExactly("/preference");
        assertThat(preference.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:preference");
        assertThat(GisLayerController.class.getDeclaredMethods())
            .extracting("name")
            .doesNotContain("favoriteList", "addFavorite", "deleteFavorites");
    }

    @Test
    void layerServiceDeclaresPreferenceOperationOnly() throws Exception {
        assertThat(IGisLayerService.class.getDeclaredMethod("saveLayerPreference", GisMapLayerPreferenceBo.class)).isNotNull();
        assertThat(IGisLayerService.class.getDeclaredMethods())
            .extracting("name")
            .doesNotContain("queryFavorites", "addFavorite", "deleteFavorites");
    }
}
