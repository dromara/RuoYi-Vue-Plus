package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisLayerController;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS图层管理控制器与菜单SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisLayerControllerPolicyTest {

    /**
     * 图层后台管理接口暴露预期路由、方法与权限码。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void layerManagementEndpointsUseExpectedPermissions() throws Exception {
        assertThat(GisLayerController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/layer");

        Method list = GisLayerController.class.getDeclaredMethod("list",
            org.dromara.gis.domain.bo.GisLayerBo.class, org.dromara.common.mybatis.core.page.PageQuery.class);
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:list");

        Method listAll = GisLayerController.class.getDeclaredMethod("listAll",
            org.dromara.gis.domain.bo.GisLayerBo.class);
        assertThat(listAll.getAnnotation(GetMapping.class).value()).containsExactly("/listAll");
        assertThat(listAll.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:list");

        Method getInfo = GisLayerController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{id}");
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:list");

        Method add = GisLayerController.class.getDeclaredMethod("add",
            org.dromara.gis.domain.bo.GisLayerBo.class);
        assertThat(add.getAnnotation(PostMapping.class).value()).isEmpty();
        assertThat(add.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:add");

        Method edit = GisLayerController.class.getDeclaredMethod("edit",
            org.dromara.gis.domain.bo.GisLayerBo.class);
        assertThat(edit.getAnnotation(PutMapping.class).value()).isEmpty();
        assertThat(edit.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:edit");

        Method changeVisible = GisLayerController.class.getDeclaredMethod("changeVisible", Long.class, Boolean.class);
        assertThat(changeVisible.getAnnotation(PutMapping.class).value()).containsExactly("/visible");
        assertThat(changeVisible.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:edit");

        Method changePublished = GisLayerController.class.getDeclaredMethod("changePublished", Long.class, Boolean.class);
        assertThat(changePublished.getAnnotation(PutMapping.class).value()).containsExactly("/publish");
        assertThat(changePublished.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:publish");

        Method remove = GisLayerController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{ids}");
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:layer:remove");
    }

    /**
     * 全量与增量SQL均初始化图层管理页面菜单和新增、修改、删除按钮权限。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void layerManagementMenuAndButtonPermissionsAreInitialized() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("图层管理");
        assertThat(sql).contains("gisControl/layer/index");
        assertThat(sql).contains("gis:layer:add");
        assertThat(sql).contains("gis:layer:edit");
        assertThat(sql).contains("gis:layer:remove");
        assertThat(sql).contains("gis:layer:publish");

        Path updateSql = repositoryRoot().resolve("script/sql/update/2026-08-31-gis-layer-management.sql");
        assertThat(updateSql).as("图层管理增量SQL必须存在").isRegularFile();
        String update = Files.readString(updateSql);
        assertThat(update).contains("图层管理");
        assertThat(update).contains("gisControl/layer/index");
        assertThat(update).contains("gis:layer:add");
        assertThat(update).contains("gis:layer:edit");
        assertThat(update).contains("gis:layer:remove");
        assertThat(update).contains("gis:layer:publish");
    }

    /**
     * 定位仓库根目录。
     *
     * @return 仓库根目录
     */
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
