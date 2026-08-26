package org.dromara.gis.control.adapter;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceControlAdapterVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.springframework.stereotype.Component;

import java.util.Collections;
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
        this.adapters = Collections.unmodifiableMap(values);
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

    /**
     * 按名称或编码过滤列出已注册的控制适配器，供配置页面选择器使用。
     *
     * @param name 适配器名称关键字，为空时不过滤
     * @param code 适配器编码关键字，为空时不过滤
     * @return 控制适配器元数据列表
     */
    public List<GisDeviceControlAdapterVo> list(String name, String code) {
        String nameKeyword = normalizeKeyword(name);
        String codeKeyword = normalizeKeyword(code);
        return adapters.values().stream()
            .filter(adapter -> matches(adapter.name(), nameKeyword))
            .filter(adapter -> matches(adapter.code(), codeKeyword))
            .map(adapter -> toVo(adapter))
            .toList();
    }

    /**
     * 列出全部已注册的控制适配器。
     *
     * @return 控制适配器元数据列表
     */
    public List<GisDeviceControlAdapterVo> list() {
        return list(null, null);
    }

    /**
     * 规范化筛选关键字。
     *
     * @param value 原始关键字
     * @return 去除首尾空白并转为小写的关键字，为空时返回null
     */
    private String normalizeKeyword(String value) {
        return StringUtils.isBlank(value) ? null : value.trim().toLowerCase();
    }

    /**
     * 判断字段是否命中关键字。
     *
     * @param value 字段值
     * @param keyword 规范化后的关键字
     * @return 命中返回true
     */
    private boolean matches(String value, String keyword) {
        return keyword == null || (value != null && value.toLowerCase().contains(keyword));
    }

    /**
     * 将适配器转换为视图对象。
     *
     * @param adapter 控制适配器
     * @return 适配器视图对象
     */
    private GisDeviceControlAdapterVo toVo(IGisDeviceControlAdapter adapter) {
        GisDeviceControlAdapterVo vo = new GisDeviceControlAdapterVo();
        vo.setCode(adapter.code());
        vo.setName(adapter.name());
        vo.setRemark(adapter.remark());
        return vo;
    }
}
