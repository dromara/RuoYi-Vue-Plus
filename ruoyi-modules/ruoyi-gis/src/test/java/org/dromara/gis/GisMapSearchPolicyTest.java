package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图检索接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapSearchPolicyTest {

    @Test
    void searchEndpointUsesMapQueryPermissionAndSearchPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("search", GisMapSearchBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/search");
    }

    @Test
    void searchModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapSearchBo.class.getDeclaredField("keyword").getType()).isEqualTo(String.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("bizTypes").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("statuses").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("enterpriseIds").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("riverIds").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("deviceHealthStatuses").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("markerProcessStatuses").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchItemVo.class.getDeclaredField("located").getType()).isEqualTo(Boolean.class);
        assertThat(GisMapSearchResultVo.class.getDeclaredField("groups").getType()).isEqualTo(java.util.List.class);
    }

    @Test
    void layerDataModelExposesAdvancedFilterFields() {
        Set<String> fieldNames = Arrays.stream(GisMapLayerDataBo.class.getDeclaredFields())
            .map(Field::getName)
            .collect(Collectors.toSet());

        assertThat(fieldNames).contains(
            "statuses",
            "enterpriseIds",
            "riverIds",
            "deviceHealthStatuses",
            "markerProcessStatuses"
        );
    }

    @Test
    void mapControllerDoesNotExposeSeparateAdvancedSearchEndpoint() {
        Set<String> paths = Arrays.stream(GisMapController.class.getDeclaredMethods())
            .filter(method -> method.isAnnotationPresent(GetMapping.class))
            .flatMap(method -> Arrays.stream(method.getAnnotation(GetMapping.class).value()))
            .collect(Collectors.toSet());

        assertThat(paths).doesNotContain("/search/advanced");
    }
}
