package org.dromara.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.system.controller.system.SysFormLockController;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.bo.SysFormLockBo;
import org.dromara.system.domain.vo.SysFormLockVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class SysFormLockPolicyTest {

    @Test
    void controllerUsesExpectedRouteAndPermissions() throws Exception {
        RequestMapping root = SysFormLockController.class.getAnnotation(RequestMapping.class);
        assertThat(root.value()).containsExactly("/system/form-lock");

        Method list = SysFormLockController.class.getDeclaredMethod("list",
            org.dromara.system.domain.bo.SysFormLockBo.class,
            org.dromara.common.mybatis.core.page.PageQuery.class);
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:list");

        Method getInfo = SysFormLockController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{lockId}");
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:query");

        Method acquire = SysFormLockController.class.getDeclaredMethod("acquire", SysFormLockAcquireBo.class);
        assertThat(acquire.getAnnotation(PostMapping.class).value()).containsExactly("/acquire");

        Method heartbeat = SysFormLockController.class.getDeclaredMethod("heartbeat", SysFormLockHeartbeatBo.class);
        assertThat(heartbeat.getAnnotation(PostMapping.class).value()).containsExactly("/heartbeat");

        Method release = SysFormLockController.class.getDeclaredMethod("release", SysFormLockReleaseBo.class);
        assertThat(release.getAnnotation(PostMapping.class).value()).containsExactly("/release");

        Method kick = SysFormLockController.class.getDeclaredMethod("kick", Long.class, SysFormLockKickBo.class);
        assertThat(kick.getAnnotation(DeleteMapping.class).value()).containsExactly("/{lockId}/kick");
        assertThat(kick.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:kick");

        Method clean = SysFormLockController.class.getDeclaredMethod("cleanExpired");
        assertThat(clean.getAnnotation(DeleteMapping.class).value()).containsExactly("/expired");
        assertThat(clean.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:clean");
    }

    @Test
    void managementVoDoesNotExposeOwnerToken() {
        assertThat(SysFormLockVo.class.getDeclaredFields())
            .extracting(java.lang.reflect.Field::getName)
            .doesNotContain("ownerToken");
        assertThat(SysFormLockBo.class.getDeclaredFields())
            .extracting(java.lang.reflect.Field::getName)
            .doesNotContain("ownerToken");
    }
}
