package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.service.IGisMapService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图要素详情接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapFeatureDetailPolicyTest {

    @Test
    void featureDetailEndpointUsesMapQueryPermissionAndDetailPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("featureDetail", GisMapFeatureDetailBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/feature-detail");
    }

    @Test
    void featureDetailModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapFeatureDetailBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisMapFeatureDetailBo.class.getDeclaredField("bizCode").getType()).isEqualTo(String.class);
        assertThat(GisMapFeatureDetailBo.class.getDeclaredField("bizId").getType()).isEqualTo(Long.class);
        assertThat(GisMapFeatureDetailVo.class.getDeclaredField("featureId").getType()).isEqualTo(String.class);
        assertThat(GisMapFeatureDetailVo.class.getDeclaredField("bizTypeName").getType()).isEqualTo(String.class);
        assertThat(GisMapFeatureDetailVo.class.getDeclaredField("located").getType()).isEqualTo(Boolean.class);
        assertThat(GisMapFeatureDetailVo.class.getDeclaredField("detail").getType()).isEqualTo(Object.class);
        assertThat(GisMapFeatureDetailVo.class.getDeclaredFields())
            .extracting("name")
            .doesNotContain("summary");
        assertThat(GisMapSearchItemVo.class.getDeclaredFields())
            .extracting("name")
            .doesNotContain("summary")
            .doesNotContain("enterpriseName", "outfallCount", "pipelineNodeName", "inletCount", "nodeInletPipelines")
            .contains("detail");
        assertThat(GisMapSearchItemVo.class.getDeclaredField("detail").getType()).isEqualTo(Object.class);
        assertThat(GisMapFavoriteVo.class.getDeclaredFields())
            .extracting("name")
            .doesNotContain("summary")
            .contains("favoriteId", "favoriteName");
        assertThat(GisMapFavoriteVo.class.getSuperclass()).isEqualTo(GisMapSearchItemVo.class);
    }

    @Test
    void mapServiceExposesFeatureDetailQuery() throws Exception {
        Method method = IGisMapService.class.getDeclaredMethod("queryFeatureDetail", GisMapFeatureDetailBo.class);

        assertThat(method.getReturnType()).isEqualTo(GisMapFeatureDetailVo.class);
    }
}
