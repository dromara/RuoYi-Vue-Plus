package org.dromara.gis.control.state;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisStateConfirmationAdapterVo;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS设备状态确认适配器注册表。
 *
 * @author Liu Hao
 */
@Component
public class GisDeviceStateConfirmationAdapterRegistry {

    private final Map<String, IGisDeviceStateConfirmationAdapter> adapters;

    /**
     * 创建状态确认适配器注册表。
     *
     * @param adapterList 状态确认适配器列表
     */
    public GisDeviceStateConfirmationAdapterRegistry(List<IGisDeviceStateConfirmationAdapter> adapterList) {
        Map<String, IGisDeviceStateConfirmationAdapter> values = new LinkedHashMap<>();
        List<IGisDeviceStateConfirmationAdapter> safeAdapters = adapterList == null ? List.of() : adapterList;
        for (IGisDeviceStateConfirmationAdapter adapter : safeAdapters) {
            if (adapter == null || StringUtils.isBlank(adapter.code())) {
                throw new IllegalStateException("状态确认适配器编码不能为空");
            }
            if (values.put(adapter.code(), adapter) != null) {
                throw new IllegalStateException("状态确认适配器编码重复: " + adapter.code());
            }
        }
        this.adapters = Collections.unmodifiableMap(values);
    }

    /**
     * 获取指定状态确认适配器，未注册时抛出业务异常。
     *
     * @param adapterCode 适配器编码
     * @return 状态确认适配器
     */
    public IGisDeviceStateConfirmationAdapter getRequired(String adapterCode) {
        if (StringUtils.isBlank(adapterCode) || !adapters.containsKey(adapterCode)) {
            throw new ServiceException("状态确认适配器未注册: " + adapterCode);
        }
        return adapters.get(adapterCode);
    }

    /**
     * 按名称或编码过滤列出已注册的状态确认适配器，供配置页面选择器使用。
     *
     * @param name 适配器名称关键字，为空时不过滤
     * @param code 适配器编码关键字，为空时不过滤
     * @return 状态确认适配器元数据列表
     */
    public List<GisStateConfirmationAdapterVo> list(String name, String code) {
        String nameKeyword = normalizeKeyword(name);
        String codeKeyword = normalizeKeyword(code);
        return adapters.values().stream()
            .filter(adapter -> matches(adapter.name(), nameKeyword))
            .filter(adapter -> matches(adapter.code(), codeKeyword))
            .map(adapter -> toVo(adapter))
            .toList();
    }

    /**
     * 列出全部已注册的状态确认适配器。
     *
     * @return 状态确认适配器元数据列表
     */
    public List<GisStateConfirmationAdapterVo> list() {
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
     * @param adapter 状态确认适配器
     * @return 适配器视图对象
     */
    private GisStateConfirmationAdapterVo toVo(IGisDeviceStateConfirmationAdapter adapter) {
        GisStateConfirmationAdapterVo vo = new GisStateConfirmationAdapterVo();
        vo.setCode(adapter.code());
        vo.setName(adapter.name());
        vo.setRemark(adapter.remark());
        return vo;
    }
}
