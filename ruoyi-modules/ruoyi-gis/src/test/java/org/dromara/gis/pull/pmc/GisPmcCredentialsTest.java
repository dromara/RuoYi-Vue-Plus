package org.dromara.gis.pull.pmc;

import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.pull.GisDevicePullException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 污染源平台凭据解析测试。
 *
 * <p>凭据来自 {@code gis_device_access_config.auth_config}，由管理员在接入配置页录入。
 * 这里守住的是「缺配置时给出可操作的提示」而不是让采集在后续步骤以空指针或
 * 「解析到 0 行」的形式失败——那两类失败在运维视图里完全看不出原因。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPmcCredentialsTest {

    /**
     * 正常解析账号、口令与业务系统编号。
     */
    @Test
    void parsesUsernamePasswordAndSysCode() {
        GisPmcCredentials credentials = GisPmcCredentials.parse(
            accessConfig("{\"username\":\"jkq\",\"password\":\"qjjkq@2020\",\"sysCode\":\"001\"}"));

        assertThat(credentials.username()).isEqualTo("jkq");
        assertThat(credentials.password()).isEqualTo("qjjkq@2020");
        assertThat(credentials.sysCode()).isEqualTo("001");
    }

    /**
     * 未填写业务系统编号时取默认值 001。
     */
    @Test
    void defaultsSysCodeWhenAbsent() {
        assertThat(GisPmcCredentials.parse(accessConfig("{\"username\":\"jkq\",\"password\":\"x\"}")).sysCode())
            .isEqualTo(GisPmcCredentials.DEFAULT_SYS_CODE);
        assertThat(GisPmcCredentials.parse(
            accessConfig("{\"username\":\"jkq\",\"password\":\"x\",\"sysCode\":\"   \"}")).sysCode())
            .isEqualTo(GisPmcCredentials.DEFAULT_SYS_CODE);
    }

    /**
     * 未录入凭据时提示到具体配置编号，便于运维直接定位。
     */
    @Test
    void rejectsBlankAuthConfigWithActionableMessage() {
        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig(null)))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("未录入平台凭据")
            .hasMessageContaining("JKQ_PMC_WATER_REALTIME");

        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("   ")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("未录入平台凭据");
    }

    /**
     * 认证信息不是合法 JSON 时报错而不是静默降级为空凭据。
     */
    @Test
    void rejectsMalformedAuthConfig() {
        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("jkq:qjjkq@2020")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("不是合法 JSON");
    }

    /**
     * JSON 合法但不是对象（例如数组、裸字符串）同样拒绝。
     */
    @Test
    void rejectsNonObjectAuthConfig() {
        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("[\"jkq\",\"qjjkq@2020\"]")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("不是合法 JSON 对象");
        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("\"jkq\"")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("不是合法 JSON 对象");
    }

    /**
     * 缺少账号或口令时报错。
     */
    @Test
    void rejectsMissingUsernameOrPassword() {
        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("{\"username\":\"\",\"password\":\"x\"}")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("缺少 username 或 password");

        assertThatThrownBy(() -> GisPmcCredentials.parse(accessConfig("{\"username\":\"jkq\"}")))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("缺少 username 或 password");
    }

    /**
     * 允许空口令：服务端是否接受由登录响应决定，本地不做额外假设。
     */
    @Test
    void allowsBlankPassword() {
        assertThat(GisPmcCredentials.parse(accessConfig("{\"username\":\"jkq\",\"password\":\"\"}")).password())
            .isEmpty();
    }

    /**
     * 接入配置整体缺失时报错。
     */
    @Test
    void rejectsMissingAccessConfig() {
        assertThatThrownBy(() -> GisPmcCredentials.parse(null))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("设备接入配置不存在");
    }

    /**
     * 构造接入配置。
     *
     * @param authConfig 认证配置
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo accessConfig(String authConfig) {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(605L);
        config.setConfigCode("JKQ_PMC_WATER_REALTIME");
        config.setAuthType("PASSWORD");
        config.setAuthConfig(authConfig);
        return config;
    }
}
