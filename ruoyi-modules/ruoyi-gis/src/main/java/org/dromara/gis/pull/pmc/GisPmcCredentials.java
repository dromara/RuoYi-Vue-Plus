package org.dromara.gis.pull.pmc;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.pull.GisDevicePullException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 污染源平台登录凭据。
 *
 * <p>存放于 {@code gis_device_access_config.auth_config}，约定为
 * {@code {"username":"…","password":"…","sysCode":"001"}}。凭据不进种子脚本与版本库，
 * 由管理员在接入配置页录入一次。</p>
 *
 * <p>这里刻意不用 {@code JsonUtils}：它内部通过 {@code SpringUtils.getBean} 取全局
 * {@code JsonMapper}，静态初始化依赖 Spring 上下文，离开容器就连单测都跑不起来。
 * 拉取链路的解析逻辑必须能离线验证（目标平台是政务站点，数据每分钟在变），
 * 因此沿用本模块既有的本地 {@code JsonMapper} 写法。</p>
 *
 * @param username 登录账号
 * @param password 登录口令
 * @param sysCode  业务系统编号，缺省 001
 * @author Liu Hao
 */
record GisPmcCredentials(String username, String password, String sysCode) {

    /**
     * 默认业务系统编号。
     */
    static final String DEFAULT_SYS_CODE = "001";

    /**
     * 本地 JSON 解析器，只用于解析不超过三个字符串字段的凭据对象。
     */
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    /**
     * 从接入配置解析凭据。
     *
     * <p>任何缺失都给出可操作的提示：凭据没录、JSON 写错、字段名写错，
     * 运维在采集任务备注里能直接看出是哪一种。</p>
     *
     * @param accessConfig 接入配置
     * @return 登录凭据
     */
    static GisPmcCredentials parse(GisDeviceAccessConfigVo accessConfig) {
        if (accessConfig == null) {
            throw new GisDevicePullException("设备接入配置不存在");
        }
        String authConfig = accessConfig.getAuthConfig();
        if (StringUtils.isBlank(authConfig)) {
            throw new GisDevicePullException(
                "接入配置未录入平台凭据，请在设备接入配置页填写账号与口令：" + accessConfig.getConfigCode());
        }
        JsonNode node;
        try {
            node = JSON_MAPPER.readTree(authConfig);
        } catch (RuntimeException e) {
            throw new GisDevicePullException(
                "接入配置的认证信息不是合法 JSON：" + accessConfig.getConfigCode(), e);
        }
        if (node == null || !node.isObject()) {
            throw new GisDevicePullException(
                "接入配置的认证信息不是合法 JSON 对象：" + accessConfig.getConfigCode());
        }
        String username = text(node.get("username"));
        String password = text(node.get("password"));
        if (StringUtils.isBlank(username) || password == null) {
            throw new GisDevicePullException(
                "接入配置的认证信息缺少 username 或 password：" + accessConfig.getConfigCode());
        }
        String sysCode = text(node.get("sysCode"));
        return new GisPmcCredentials(username, password,
            StringUtils.isBlank(sysCode) ? DEFAULT_SYS_CODE : sysCode.trim());
    }

    /**
     * 读取字符串字段。
     *
     * @param node 字段节点
     * @return 字段值，缺失或为 null 时返回 null
     */
    private static String text(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.isValueNode()) {
            return null;
        }
        return node.asString();
    }
}
