package org.dromara.gis.pull;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 设备主动拉取适配器注册表。
 *
 * <p>按协议编码索引。同一协议允许注册多个适配器（例如同一平台的新旧两版页面），
 * 此时按 {@link Order} 升序取优先级最高的一个；未标注 {@code @Order} 的视为最低优先级。
 * 同优先级时再按类名排序，使分发结果与 Spring 的 Bean 发现顺序无关——
 * 否则在不同环境下可能选中不同适配器。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
public class GisDevicePullAdapterRegistry {

    /**
     * 协议编码到候选适配器的有序映射（列表首项优先级最高）。
     */
    private final Map<String, List<IGisDevicePullAdapter>> adapters;

    /**
     * 创建适配器注册表。
     *
     * @param adapterList Spring 容器发现的拉取适配器
     */
    public GisDevicePullAdapterRegistry(List<IGisDevicePullAdapter> adapterList) {
        Map<String, List<IGisDevicePullAdapter>> index = new LinkedHashMap<>();
        List<IGisDevicePullAdapter> safeAdapters = adapterList == null ? List.of() : new ArrayList<>(adapterList);
        safeAdapters.sort(AnnotationAwareOrderComparator.INSTANCE.thenComparing(
            adapter -> adapter.getClass().getName()));
        for (IGisDevicePullAdapter adapter : safeAdapters) {
            if (adapter == null || StringUtils.isBlank(adapter.code())) {
                throw new IllegalStateException("拉取适配器协议编码不能为空");
            }
            index.computeIfAbsent(adapter.code(), key -> new ArrayList<>()).add(adapter);
        }
        Map<String, List<IGisDevicePullAdapter>> frozen = new LinkedHashMap<>();
        index.forEach((code, candidates) -> {
            if (candidates.size() > 1) {
                log.info("协议 {} 注册了 {} 个拉取适配器，取优先级最高者：{}",
                    code, candidates.size(), candidates.getFirst().getClass().getSimpleName());
            }
            frozen.put(code, List.copyOf(candidates));
        });
        this.adapters = Collections.unmodifiableMap(frozen);
    }

    /**
     * 按协议编码获取优先级最高的适配器，未注册时抛出业务异常。
     *
     * @param protocolType 协议编码
     * @return 拉取适配器
     */
    public IGisDevicePullAdapter getRequired(String protocolType) {
        return find(protocolType)
            .orElseThrow(() -> new ServiceException("未注册设备拉取适配器，协议类型：" + protocolType));
    }

    /**
     * 按协议编码查找优先级最高的适配器。
     *
     * @param protocolType 协议编码
     * @return 适配器，未注册时返回空
     */
    public Optional<IGisDevicePullAdapter> find(String protocolType) {
        if (StringUtils.isBlank(protocolType)) {
            return Optional.empty();
        }
        List<IGisDevicePullAdapter> candidates = adapters.get(protocolType.trim());
        return candidates == null || candidates.isEmpty()
            ? Optional.empty()
            : Optional.of(candidates.getFirst());
    }

    /**
     * 列出全部已注册的拉取适配器（按协议编码排序，同一协议内按优先级）。
     *
     * @return 适配器列表
     */
    public List<IGisDevicePullAdapter> list() {
        return adapters.values().stream().flatMap(List::stream).toList();
    }

    /**
     * 列出指定协议的全部候选适配器，按优先级排列。
     *
     * @param protocolType 协议编码
     * @return 候选适配器列表
     */
    public List<IGisDevicePullAdapter> listCandidates(String protocolType) {
        if (StringUtils.isBlank(protocolType)) {
            return List.of();
        }
        List<IGisDevicePullAdapter> candidates = adapters.get(protocolType.trim());
        return candidates == null ? List.of() : candidates;
    }

    /**
     * 判断指定协议是否已注册适配器。
     *
     * @param protocolType 协议编码
     * @return true 表示已注册
     */
    public boolean supports(String protocolType) {
        return find(protocolType).isPresent();
    }
}
