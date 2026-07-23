package org.dromara.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import org.dromara.system.controller.system.SysUserController;
import org.dromara.system.domain.bo.SysDeptBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 系统用户权限策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class SysUserPermissionPolicyTest {

    @Test
    void deptTreeSupportsGisPermissionWithoutSystemUserListPermission() throws Exception {
        Method deptTree = SysUserController.class.getDeclaredMethod("deptTree", SysDeptBo.class);
        SaCheckPermission permission = deptTree.getAnnotation(SaCheckPermission.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).containsExactlyInAnyOrder("system:user:list", "gis:dept:tree");
        assertThat(permission.mode()).isEqualTo(SaMode.OR);
    }

    @Test
    void gisSqlDefinesDeptTreePermission() throws Exception {
        Path repositoryRoot = repositoryRoot();
        String gisSql = Files.readString(repositoryRoot.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot.resolve("script/sql/update/2026-07-23-gis-dept-tree-permission.sql"));

        assertThat(gisSql).contains("gis:dept:tree");
        assertThat(updateSql).contains("gis:dept:tree");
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
