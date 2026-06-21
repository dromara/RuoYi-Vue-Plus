package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.vo.GisMapRelationGroupVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.service.IGisMapService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图关联设施接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapRelationPolicyTest {

    @Test
    void relationEndpointUsesMapQueryPermissionAndRelationsPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("relations", GisMapRelationBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/relations");
    }

    @Test
    void relationModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapRelationBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisMapRelationBo.class.getDeclaredField("bizId").getType()).isEqualTo(Long.class);
        assertThat(GisMapRelationResultVo.class.getDeclaredField("source").getType()).isEqualTo(GisMapSearchItemVo.class);
        assertThat(GisMapRelationResultVo.class.getDeclaredField("groups").getType()).isEqualTo(List.class);
        assertThat(GisMapRelationGroupVo.class.getDeclaredField("relationType").getType()).isEqualTo(String.class);
        assertThat(GisMapRelationGroupVo.class.getDeclaredField("relationName").getType()).isEqualTo(String.class);
        assertThat(GisMapRelationGroupVo.class.getDeclaredField("total").getType()).isEqualTo(Long.class);
        assertThat(GisMapRelationGroupVo.class.getDeclaredField("items").getType()).isEqualTo(List.class);
    }

    @Test
    void mapServiceExposesRelationQuery() throws Exception {
        Method method = IGisMapService.class.getDeclaredMethod("queryRelations", GisMapRelationBo.class);

        assertThat(method.getReturnType()).isEqualTo(GisMapRelationResultVo.class);
    }
}
