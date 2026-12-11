package org.dromara.web.service;

import me.zhyd.oauth.model.AuthToken;
import me.zhyd.oauth.model.AuthUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.SysSocial;
import org.dromara.system.service.ISysSocialService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SocialRegistrationTest {
    private final ISysSocialService bindings = mock();
    private final SysLoginService login = new SysLoginService(mock(), bindings, mock(), mock(), mock(), mock());

    private AuthUser account() {
        return AuthUser.builder().source("GITHUB").uuid("123").username("alice")
            .token(AuthToken.builder().accessToken("test-token").build()).build();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void alreadyBoundExternalAccountExplainsOwnerAndRejectsBeforeAnyWrite(boolean currentUser) {
        var existing = new SysSocial();
        existing.setUserId(currentUser ? 51L : 52L);
        when(bindings.listByAuthId("GITHUB123")).thenReturn(List.of(existing));
        try (var session = mockStatic(LoginHelper.class)) {
            session.when(LoginHelper::getUserId).thenReturn(51L);
            var error = assertThrows(ServiceException.class, () -> login.socialRegister(account()));
            assertEquals(currentUser
                ? "当前授权的仍是已绑定账号，请在第三方平台切换账号后重试"
                : "该第三方账号已绑定其他用户，请使用其他账号授权", error.getMessage());
            verify(bindings).listByAuthId("GITHUB123");
            verifyNoMoreInteractions(bindings);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void freeExternalAccountUsesExistingBindingOnlyForSameUserAndPlatform(boolean existing) {
        var previous = new SysSocial();
        previous.setId(71L);
        when(bindings.listByUserIdAndSource(51L, "GITHUB")).thenReturn(existing ? List.of(previous) : List.of());
        try (var session = mockStatic(LoginHelper.class)) {
            session.when(LoginHelper::getUserId).thenReturn(51L);
            login.socialRegister(account());
            var saved = ArgumentCaptor.forClass(SysSocial.class);
            verify(bindings).listByAuthId("GITHUB123");
            verify(bindings).listByUserIdAndSource(51L, "GITHUB");
            if (existing) {
                verify(bindings).updateById(saved.capture());
                assertEquals(71L, saved.getValue().getId());
            } else {
                verify(bindings).insert(saved.capture());
                assertNull(saved.getValue().getId());
            }
            verifyNoMoreInteractions(bindings);
            assertEquals(51L, saved.getValue().getUserId());
            assertEquals("GITHUB123", saved.getValue().getAuthId());
            assertEquals("123", saved.getValue().getOpenId());
        }
    }
}
