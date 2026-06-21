package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapFavoriteBo;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;
import org.dromara.gis.service.IGisMapService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图收藏接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapFavoritePolicyTest {

    @Test
    void favoriteListEndpointUsesMapQueryPermissionAndListPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("favoriteList");

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/favorite/list");
    }

    @Test
    void addFavoriteEndpointUsesFavoritePermissionAndPostPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("addFavorite", GisMapFavoriteBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:favorite");
        assertThat(method.getAnnotation(PostMapping.class).value()).containsExactly("/favorite");
    }

    @Test
    void deleteFavoriteEndpointUsesFavoritePermissionAndDeletePath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("deleteFavorites", Long[].class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:favorite");
        assertThat(method.getAnnotation(DeleteMapping.class).value()).containsExactly("/favorite/{favoriteIds}");
    }

    @Test
    void favoriteModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapFavoriteBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisMapFavoriteBo.class.getDeclaredField("bizId").getType()).isEqualTo(Long.class);
        assertThat(GisMapFavoriteBo.class.getDeclaredField("favoriteName").getType()).isEqualTo(String.class);
        assertThat(GisMapFavoriteVo.class.getDeclaredField("favoriteId").getType()).isEqualTo(Long.class);
        assertThat(GisMapFavoriteVo.class.getDeclaredField("userId").getType()).isEqualTo(Long.class);
        assertThat(GisMapFavoriteVo.class.getDeclaredField("featureId").getType()).isEqualTo(String.class);
        assertThat(GisMapFavoriteVo.class.getDeclaredField("located").getType()).isEqualTo(Boolean.class);
    }

    @Test
    void mapServiceExposesFavoriteOperations() throws Exception {
        Method listMethod = IGisMapService.class.getDeclaredMethod("queryFavorites");
        Method addMethod = IGisMapService.class.getDeclaredMethod("addFavorite", GisMapFavoriteBo.class);
        Method deleteMethod = IGisMapService.class.getDeclaredMethod("deleteFavorites", Long[].class);

        assertThat(listMethod.getReturnType()).isEqualTo(List.class);
        assertThat(addMethod.getReturnType()).isEqualTo(Boolean.class);
        assertThat(deleteMethod.getReturnType()).isEqualTo(Boolean.class);
    }
}
