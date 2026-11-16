package org.dromara.gis.client;

import lombok.Getter;

import java.io.Serial;

/**
 * 星流开放接口异常。
 *
 * @author Liu Hao
 */
@Getter
public class StarStreamException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 星流响应体里的业务码；网络/解析类错误固定为 502。
     */
    private final int code;

    /**
     * 星流响应体 data.request_id，排障用。
     */
    private final String requestId;

    /**
     * 构造异常。
     *
     * @param code      业务码
     * @param message   错误信息
     * @param requestId 请求标识
     */
    public StarStreamException(int code, String message, String requestId) {
        super(message);
        this.code = code;
        this.requestId = requestId;
    }
}
