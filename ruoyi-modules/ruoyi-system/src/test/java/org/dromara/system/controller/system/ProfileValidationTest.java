package org.dromara.system.controller.system;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.dromara.system.domain.bo.SysUserProfileBo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 个人资料字段校验测试，覆盖单项更新和联系方式解绑语义。
 *
 * @author AprilWind
 */
class ProfileValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void initializeValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void permitsOmittedFieldsAndExplicitContactUnbinding() {
        var profile = new SysUserProfileBo();
        assertTrue(validator.validate(profile).isEmpty());
        profile.setPhoneNumber("");
        profile.setEmail("");
        assertTrue(validator.validate(profile).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n", "\u3000", "\u00a0"})
    void rejectsBlankNicknameWhenProvided(String value) {
        var profile = new SysUserProfileBo();
        profile.setNickName(value);
        assertFalse(validator.validateProperty(profile, "nickName").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "12812345678", "138123456789", "1381234567a", " 13812345678", " "})
    void rejectsInvalidPhoneNumber(String value) {
        var profile = new SysUserProfileBo();
        profile.setPhoneNumber(value);
        assertFalse(validator.validateProperty(profile, "phoneNumber").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "2"})
    void permitsSupportedGender(String value) {
        var profile = new SysUserProfileBo();
        profile.setGender(value);
        assertTrue(validator.validate(profile).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "3", "男", "01"})
    void rejectsUnsupportedGender(String value) {
        var profile = new SysUserProfileBo();
        profile.setGender(value);
        assertFalse(validator.validateProperty(profile, "gender").isEmpty());
    }

    @Test
    void permitsValidContactAndNickname() {
        var profile = new SysUserProfileBo();
        profile.setNickName("新昵称");
        profile.setPhoneNumber("13812345678");
        profile.setEmail("alice@example.com");
        assertTrue(validator.validate(profile).isEmpty());
    }

    @Test
    void rejectsInvalidRequestBeforeCallingServices() throws Exception {
        var users = mock(org.dromara.system.service.ISysUserService.class);
        var socials = mock(org.dromara.system.service.ISysSocialService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new SysProfileController(users, socials)).build();
        var result = mvc.perform(put("/system/user/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phoneNumber\":\"123\",\"gender\":\"3\",\"nickName\":\" \"}"))
            .andExpect(status().isBadRequest()).andReturn();
        var error = assertInstanceOf(MethodArgumentNotValidException.class, result.getResolvedException());
        assertTrue(error.getBindingResult().hasFieldErrors("phoneNumber"));
        assertTrue(error.getBindingResult().hasFieldErrors("gender"));
        assertTrue(error.getBindingResult().hasFieldErrors("nickName"));
        verifyNoInteractions(users, socials);
    }
}
