package org.dromara.gis.control.state;

/**
 * GIS设备状态确认结果。
 *
 * @param decision 确认决定
 * @param message 结果说明
 * @author Liu Hao
 */
public record GisStateConfirmationResult(GisStateConfirmationDecision decision, String message) {

    /**
     * 状态确认决定。
     */
    public enum GisStateConfirmationDecision {
        /** 已确认达到目标状态。 */
        CONFIRMED,
        /** 明确拒绝，无法达到目标状态。 */
        REJECTED,
        /** 指标尚未出现，继续等待。 */
        PENDING
    }

    /**
     * 创建确认成功结果。
     *
     * @param message 结果说明
     * @return 确认结果
     */
    public static GisStateConfirmationResult confirmed(String message) {
        return new GisStateConfirmationResult(GisStateConfirmationDecision.CONFIRMED, message);
    }

    /**
     * 创建明确拒绝结果。
     *
     * @param message 结果说明
     * @return 确认结果
     */
    public static GisStateConfirmationResult rejected(String message) {
        return new GisStateConfirmationResult(GisStateConfirmationDecision.REJECTED, message);
    }

    /**
     * 创建继续等待结果。
     *
     * @param message 结果说明
     * @return 确认结果
     */
    public static GisStateConfirmationResult pending(String message) {
        return new GisStateConfirmationResult(GisStateConfirmationDecision.PENDING, message);
    }
}
