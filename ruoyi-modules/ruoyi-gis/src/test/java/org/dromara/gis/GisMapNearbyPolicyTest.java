package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.vo.GisMapNearbyGroupVo;
import org.dromara.gis.domain.vo.GisMapNearbyItemVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.service.IGisMapService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图周边设施接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapNearbyPolicyTest {

    @Test
    void nearbyEndpointUsesMapQueryPermissionAndNearbyPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("nearby", GisMapNearbyBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/nearby");
    }

    @Test
    void nearbyModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapNearbyBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("bizId").getType()).isEqualTo(Long.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("longitude").getType()).isEqualTo(Double.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("latitude").getType()).isEqualTo(Double.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("radiusMeters").getType()).isEqualTo(Integer.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("bizTypes").getType()).isEqualTo(List.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("includeDisabled").getType()).isEqualTo(Boolean.class);
        assertThat(GisMapNearbyBo.class.getDeclaredField("limit").getType()).isEqualTo(Integer.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("source").getType()).isEqualTo(GisMapSearchItemVo.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("centerLongitude").getType()).isEqualTo(Double.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("centerLatitude").getType()).isEqualTo(Double.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("radiusMeters").getType()).isEqualTo(Integer.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("total").getType()).isEqualTo(Long.class);
        assertThat(GisMapNearbyResultVo.class.getDeclaredField("groups").getType()).isEqualTo(List.class);
        assertThat(GisMapNearbyGroupVo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisMapNearbyGroupVo.class.getDeclaredField("bizTypeName").getType()).isEqualTo(String.class);
        assertThat(GisMapNearbyGroupVo.class.getDeclaredField("count").getType()).isEqualTo(Long.class);
        assertThat(GisMapNearbyGroupVo.class.getDeclaredField("items").getType()).isEqualTo(List.class);
        assertThat(GisMapNearbyItemVo.class.getDeclaredField("distanceMeters").getType()).isEqualTo(Double.class);
    }

    @Test
    void mapServiceExposesNearbyQuery() throws Exception {
        Method method = IGisMapService.class.getDeclaredMethod("queryNearby", GisMapNearbyBo.class);

        assertThat(method.getReturnType()).isEqualTo(GisMapNearbyResultVo.class);
    }

    @Test
    void nearbyCandidateCacheKeyContainsUserIdAndMapServiceKeepsRealtimeApisUncached() throws IOException {
        String cacheService = Files.readString(Path.of("src/main/java/org/dromara/gis/service/cache/GisMapNearbyCandidateCacheService.java"));
        String mapService = Files.readString(Path.of("src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java"));

        assertThat(cacheService).contains("GisCacheNames.GIS_MAP_NEARBY_CANDIDATE");
        assertThat(cacheService).contains("userId");
        assertThat(mapService).doesNotContain("@Cacheable");
    }
}
