package org.dromara.gis.control.state;

/**
 * GIS设备状态确认规则适配器。
 *
 * @author Liu Hao
 */
public interface IGisDeviceStateConfirmationAdapter {

    /**
     * 获取适配器编码。
     *
     * @return 适配器编码
     */
    String code();

    /**
     * 获取适配器显示名称，供配置页面选择器展示与筛选。
     *
     * @return 适配器名称
     */
    default String name() {
        return code();
    }

    /**
     * 获取适配器备注说明，供配置页面选择器展示。
     *
     * @return 适配器备注
     */
    default String remark() {
        return "";
    }

    /**
     * 依据确认上下文判断设备是否达到动作目标状态。
     *
     * @param context 状态确认上下文
     * @return 确认结果，包含确认成功、明确拒绝和继续等待三种决定
     */
    GisStateConfirmationResult confirm(GisStateConfirmationContext context);
}
