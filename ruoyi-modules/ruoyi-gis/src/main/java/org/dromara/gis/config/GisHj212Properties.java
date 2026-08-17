package org.dromara.gis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * GIS HJ212 TCP服务配置属性。
 *
 * @author Liu Hao
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.hj212")
public class GisHj212Properties {

    /**
     * 是否启用HJ212 TCP服务。
     */
    private boolean enabled = false;

    /**
     * 监听地址。
     */
    private String bindAddress = "0.0.0.0";

    /**
     * 监听端口。
     */
    private int port = 9021;

    /**
     * 连接接收线程数。
     */
    private int bossThreads = 1;

    /**
     * 网络IO线程数，非正数时按CPU数量计算。
     */
    private int workerThreads = 0;

    /**
     * 业务处理线程数，非正数时按CPU数量计算。
     */
    private int businessThreads = 0;

    /**
     * 连接读空闲超时秒数。
     */
    private int idleTimeoutSeconds = 300;

    /**
     * 单帧最大数据段长度。
     */
    private int maxFrameLength = 8192;

    /**
     * 解析实际网络IO线程数。
     *
     * @return 实际网络IO线程数
     */
    public int resolveWorkerThreads() {
        return workerThreads > 0 ? workerThreads : Math.max(2, Runtime.getRuntime().availableProcessors());
    }

    /**
     * 解析实际业务处理线程数。
     *
     * @return 实际业务处理线程数
     */
    public int resolveBusinessThreads() {
        return businessThreads > 0 ? businessThreads : Math.max(4, Runtime.getRuntime().availableProcessors() * 2);
    }
}
