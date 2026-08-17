package org.dromara.gis.hj212.protocol;

import lombok.Getter;

/**
 * HJ212协议解析异常。
 *
 * @author Liu Hao
 */
@Getter
public class GisHj212ProtocolException extends RuntimeException {

    /**
     * 协议结果码。
     */
    private final int resultCode;

    /**
     * 可恢复的请求编号。
     */
    private final String qn;

    /**
     * 可恢复的设备编号。
     */
    private final String mn;

    /**
     * 可恢复的访问密码，不参与异常消息。
     */
    private final String pw;

    /**
     * 是否需要关闭连接。
     */
    private final boolean closeConnection;

    /**
     * 创建协议异常。
     *
     * @param resultCode 协议结果码
     * @param message 错误描述
     */
    public GisHj212ProtocolException(int resultCode, String message) {
        this(resultCode, message, null, null, null, false);
    }

    /**
     * 创建带上下文的协议异常。
     *
     * @param resultCode 协议结果码
     * @param message 错误描述
     * @param qn 请求编号
     * @param mn 设备编号
     * @param pw 访问密码
     */
    public GisHj212ProtocolException(int resultCode, String message, String qn, String mn, String pw) {
        this(resultCode, message, qn, mn, pw, false);
    }

    /**
     * 创建协议异常。
     *
     * @param resultCode 协议结果码
     * @param message 错误描述
     * @param qn 请求编号
     * @param mn 设备编号
     * @param pw 访问密码
     * @param closeConnection 是否关闭连接
     */
    public GisHj212ProtocolException(int resultCode, String message, String qn, String mn, String pw,
                                     boolean closeConnection) {
        super(message);
        this.resultCode = resultCode;
        this.qn = qn;
        this.mn = mn;
        this.pw = pw;
        this.closeConnection = closeConnection;
    }
}
