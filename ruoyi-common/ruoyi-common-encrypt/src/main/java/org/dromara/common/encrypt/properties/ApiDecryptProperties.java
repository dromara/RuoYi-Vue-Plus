package org.dromara.common.encrypt.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * api解密属性配置类
 *
 * @author wdhcr
 */
@Data
@ConfigurationProperties(prefix = "api-decrypt")
public class ApiDecryptProperties {

    /**
     * 加密开关
     */
    private Boolean enabled;

    /**
     * 头部标识
     */
    private String headerFlag = "encrypt-key";

    /**
     * 用于解密请求头中密钥信封的 SM2 私钥
     */
    private String privateKey;

    /**
     * 加密接口请求体最大字节数，按传输编码后的大小计算。
     */
    private int maxBodyBytes = 8 * 1024 * 1024;
}
