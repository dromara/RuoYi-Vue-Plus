package org.dromara.gis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 星流视频平台配置属性。
 *
 * @author Liu Hao
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.video.starstream")
public class StarStreamProperties {

    /**
     * 是否启用星流直播对接。
     */
    private Boolean enabled = Boolean.TRUE;

    /**
     * 星流服务基址，**后端调用用**，例如 http://192.168.77.42:60011。
     *
     * <p>容器内的后端不能用公网地址访问同机服务（NAT 回流不通），所以这里一般填内网地址。</p>
     */
    private String baseUrl;

    /**
     * 返回给浏览器的播放地址基址，例如 http://36.152.16.106:60011。
     *
     * <p>为空时沿用 {@link #baseUrl}。后端调用与浏览器访问的地址可能不同
     * （内网可达 ≠ 外网可达），所以单独留一个字段。</p>
     */
    private String publicBaseUrl;

    /**
     * 星流开放接口密钥（ssk_ 开头），建议通过环境变量注入。
     */
    private String apiKey;

    /**
     * 国标流应用名，固定 gb28181。
     */
    private String app = "gb28181";

    /**
     * 返回地址前是否先调用一次点火接口。
     */
    private Boolean warmupEnabled = Boolean.TRUE;

    /**
     * 点火后等待流真正起来的毫秒数；0 表示只点火不等待。
     */
    private Integer warmupWaitMs = 8000;

    /**
     * 连接超时（毫秒）。
     */
    private Integer connectTimeoutMs = 3000;

    /**
     * 读取超时（毫秒）。
     */
    private Integer readTimeoutMs = 5000;

    /**
     * 列通道时的每页条数。
     */
    private Integer pageSize = 100;
}
