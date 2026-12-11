package org.dromara.system.controller.system;

import cn.hutool.crypto.digest.BCrypt;
import org.dromara.common.core.domain.R;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.bo.SysUserProfileBo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysUserService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileUpdateControllerTest {
    private final ISysUserService users = mock();
    private final SysProfileController controller = new SysProfileController(users, mock());

    @BeforeEach
    void existingAccount() {
        var user = new SysUserVo();
        user.setUserId(32L);
        user.setPassword(BCrypt.hashpw("current-password"));
        when(users.selectUserById(32L)).thenReturn(user);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsDuplicateContactBeforeUpdating(boolean duplicatePhone) {
        var request = new SysUserProfileBo();
        request.setPassword("current-password");
        request.setPhoneNumber("13800000001");
        request.setEmail("alice@example.org");
        when(users.checkPhoneUnique(any())).thenReturn(!duplicatePhone);
        when(users.checkEmailUnique(any())).thenReturn(false);
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(32L);
            var response = controller.updateProfile(request);
            assertTrue(R.isError(response));
            assertEquals(duplicatePhone ? "该手机号已被其他账号绑定" : "该邮箱已被其他账号绑定", response.getMsg());
            verify(users, never()).updateUserProfile(any());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void writesProfileForSignedInUserAndReportsAffectedRows(int rows) {
        var request = new SysUserProfileBo();
        request.setPassword("current-password");
        request.setNickName("Alice");
        when(users.updateUserProfile(any())).thenReturn(rows);
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(32L);
            assertEquals(rows > 0, R.isSuccess(controller.updateProfile(request)));
            var saved = ArgumentCaptor.forClass(SysUserBo.class);
            verify(users).updateUserProfile(saved.capture());
            assertEquals(32L, saved.getValue().getUserId());
            assertEquals("Alice", saved.getValue().getNickName());
        }
    }

    @Test
    void rejectsWrongPasswordBeforeWriting() {
        var request = new SysUserProfileBo();
        request.setPassword("wrong-password");
        request.setNickName("Alice");
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(32L);
            assertEquals("身份核验密码不正确", controller.updateProfile(request).getMsg());
            verify(users, never()).updateUserProfile(any());
        }
    }

    @Test
    void preservesEmptyContactValuesForUnbinding() {
        var request = new SysUserProfileBo();
        request.setPassword("current-password");
        request.setPhoneNumber("");
        request.setEmail("");
        when(users.updateUserProfile(any())).thenReturn(1);
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(32L);
            assertTrue(R.isSuccess(controller.updateProfile(request)));
            var saved = ArgumentCaptor.forClass(SysUserBo.class);
            verify(users).updateUserProfile(saved.capture());
            assertEquals("", saved.getValue().getPhoneNumber());
            assertEquals("", saved.getValue().getEmail());
            assertNull(saved.getValue().getNickName());
            verify(users, never()).checkPhoneUnique(any());
            verify(users, never()).checkEmailUnique(any());
        }
    }
}
