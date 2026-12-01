package org.dromara.gis.sl651.protocol;

/**
 * SL 651-2014 协议异常。
 *
 * @author Liu Hao
 */
public class GisSl651ProtocolException extends RuntimeException {

    /**
     * 协议结果码。
     */
    private final int resultCode;

    /**
     * 创建协议异常。
     *
     * @param resultCode 协议结果码
     * @param message    异常说明
     */
    public GisSl651ProtocolException(int resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    /**
     * 创建带原因的协议异常。
     *
     * @param resultCode 协议结果码
     * @param message    异常说明
     * @param cause      原因
     */
    public GisSl651ProtocolException(int resultCode, String message, Throwable cause) {
        super(message, cause);
        this.resultCode = resultCode;
    }

    /**
     * 获取协议结果码。
     *
     * @return 协议结果码
     */
    public int getResultCode() {
        return resultCode;
    }
}
