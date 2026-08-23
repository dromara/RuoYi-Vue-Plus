package org.dromara.gis.control.adapter;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS设备控制协议适配器注册表。
 *
 * @author Liu Hao
 */
@Component
public class GisDeviceControlAdapterRegistry {

    private final Map<String, IGisDeviceControlAdapter> adapters;

    /**
     * 创建适配器注册表。
     *
     * @param adapterList 协议适配器列表
     */
    public GisDeviceControlAdapterRegistry(List<IGisDeviceControlAdapter> adapterList) {
        Map<String, IGisDeviceControlAdapter> values = new LinkedHashMap<>();
        List<IGisDeviceControlAdapter> safeAdapters = adapterList == null ? List.of() : adapterList;
        for (IGisDeviceControlAdapter adapter : safeAdapters) {
            if (adapter == null || StringUtils.isBlank(adapter.code())) {
                throw new IllegalStateException("控制适配器编码不能为空");
            }
            if (values.put(adapter.code(), adapter) != null) {
                throw new IllegalStateException("控制适配器编码重复: " + adapter.code());
            }
        }
        this.adapters = Map.copyOf(values);
    }

    /**
     * 按动作配置准备协议请求。
     *
     * @param adapterCode 适配器编码
     * @param device 目标设备
     * @param action 动作配置
     * @param actionParams 动作参数JSON
     * @param correlationId 请求关联ID
     * @return 协议请求
     */
    public GisDeviceControlRequest prepare(String adapterCode, GisMonitorDeviceVo device,
                                           GisDeviceControlActionVo action, String actionParams,
                                           String correlationId) {
        IGisDeviceControlAdapter adapter = getRequired(adapterCode);
        if (action == null || StringUtils.isBlank(action.getActionCode())) {
            throw new ServiceException("控制动作编码不能为空");
        }
        GisDeviceControlRequest request = GisDeviceControlRequest.of(device, action, actionParams, correlationId);
        return adapter.prepare(request);
    }

    /**
     * 获取指定适配器。
     *
     * @param adapterCode 适配器编码
     * @return 适配器
     */
    public IGisDeviceControlAdapter getRequired(String adapterCode) {
        if (StringUtils.isBlank(adapterCode) || !adapters.containsKey(adapterCode)) {
            throw new ServiceException("控制适配器未注册: " + adapterCode);
        }
        return adapters.get(adapterCode);
    }
}
