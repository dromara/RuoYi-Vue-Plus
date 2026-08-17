package org.dromara.gis.hj212.protocol;

/**
 * HJ212协议解析异常。
 *
 * @author Liu Hao
 */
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

    /**
     * 获取协议结果码。
     *
     * @return 协议结果码
     */
    public int getResultCode() {
        return resultCode;
    }

    /**
     * 获取请求编号。
     *
     * @return 请求编号
     */
    public String getQn() {
        return qn;
    }

    /**
     * 获取设备编号。
     *
     * @return 设备编号
     */
    public String getMn() {
        return mn;
    }

    /**
     * 获取访问密码。
     *
     * @return 访问密码
     */
    public String getPw() {
        return pw;
    }

    /**
     * 判断是否关闭连接。
     *
     * @return true表示关闭连接
     */
    public boolean isCloseConnection() {
        return closeConnection;
    }
}
