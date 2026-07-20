package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.controller.GisMarkerController;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMarkerProcessStatusEnum;
import org.dromara.gis.enums.GisMarkerTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibilityScopeEnum;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.service.IGisMarkerService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS用户标注点接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMarkerPolicyTest {

    @Test
    void markerControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisMarkerController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/marker");

        Method list = GisMarkerController.class.getDeclaredMethod(
            "list",
            GisMarkerBo.class,
            org.dromara.common.mybatis.core.page.PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:list");
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

        Method getInfo = GisMarkerController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:query");
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{markerId}");

        Method add = GisMarkerController.class.getDeclaredMethod("add", GisMarkerBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:add");
        assertThat(add.getAnnotation(PostMapping.class).value()).isEmpty();

        Method edit = GisMarkerController.class.getDeclaredMethod("edit", GisMarkerBo.class);
        assertThat(edit.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:edit");
        assertThat(edit.getAnnotation(PutMapping.class).value()).isEmpty();

        Method status = GisMarkerController.class.getDeclaredMethod("status", GisMarkerBo.class);
        assertThat(status.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:status");
        assertThat(status.getAnnotation(PutMapping.class).value()).containsExactly("/status");

        Method remove = GisMarkerController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{markerIds}");
    }

    @Test
    void markerModelsExposeRequiredFields() throws Exception {
        assertThat(GisMarker.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarker.class.getDeclaredField("markerCode").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerName").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerType").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("longitude").getType()).isEqualTo(Double.class);
        assertThat(GisMarker.class.getDeclaredField("latitude").getType()).isEqualTo(Double.class);
        assertThat(GisMarker.class.getDeclaredField("visibilityScope").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("processStatus").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisMarkerBo.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerVo.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
    }

    @Test
    void markerProcessRecordVoTranslatesProcessUserName() throws Exception {
        Field field = GisMarkerProcessRecordVo.class.getDeclaredField("processUserName");
        assertThat(field.getType()).isEqualTo(String.class);
        Translation translation = field.getAnnotation(Translation.class);
        assertThat(translation.type()).isEqualTo(TransConstant.USER_ID_TO_NICKNAME);
        assertThat(translation.mapper()).isEqualTo("processUserId");
    }

    @Test
    void markerVoTranslatesCreateUserName() throws Exception {
        Field field = GisMarkerVo.class.getDeclaredField("createUserName");
        assertThat(field.getType()).isEqualTo(String.class);
        Translation translation = field.getAnnotation(Translation.class);
        assertThat(translation.type()).isEqualTo(TransConstant.USER_ID_TO_NICKNAME);
        assertThat(translation.mapper()).isEqualTo("createUserId");
    }

    @Test
    void markerEnumsExposeRequiredCodes() {
        assertThat(GisMarkerTypeEnum.PROBLEM.getCode()).isEqualTo("PROBLEM");
        assertThat(GisMarkerProcessStatusEnum.PENDING.getCode()).isEqualTo("PENDING");
        assertThat(GisMarkerProcessStatusEnum.getInfoByCode("PROCESSING")).isEqualTo("处理中");
        assertThat(GisMarkerVisibilityScopeEnum.PRIVATE.getCode()).isEqualTo("PRIVATE");
        assertThat(GisMapBizTypeEnum.MARKER.getCode()).isEqualTo("MARKER");
        assertThat(GisMapBizTypeEnum.MARKER.getLayerCode()).isEqualTo("marker");
    }

    @Test
    void markerServiceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisMarkerMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("GisDeptDataPermissionMapper");
        assertThat(IGisMarkerService.class.getDeclaredMethod("queryById", Long.class).getReturnType())
            .isEqualTo(GisMarkerVo.class);
        assertThat(IGisMarkerService.class.getDeclaredMethod("updateStatus", Long.class, String.class).getReturnType())
            .isEqualTo(Boolean.class);
        assertThat(IGisMarkerService.class.getDeclaredMethod("updateStatusDirect", Long.class, String.class).getReturnType())
            .isEqualTo(Boolean.class);
    }

    @Test
    void markerSqlDeclaresTableLayerMenuAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_marker");
        assertThat(sql).contains("comment = 'GIS用户标注点表'");
        assertThat(sql).contains("comment '标注编号'");
        assertThat(sql).contains("'marker', '用户标注点', 'POINT', 'MARKER'");
        assertThat(sql).contains("gis:marker:list");
        assertThat(sql).contains("gis:marker:status");
        assertThat(sql).contains("gis_marker_type");
        assertThat(sql).contains("gis_marker_process_status");
        assertThat(sql).contains("gis_marker_visibility_scope");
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
