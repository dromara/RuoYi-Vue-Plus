package org.dromara.gis.pull;

import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 设备主动拉取适配器注册表测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDevicePullAdapterRegistryTest {

    /**
     * 按协议编码选中对应适配器。
     */
    @Test
    void selectsAdapterByProtocolType() {
        PmcAdapter pmc = new PmcAdapter();
        GisDevicePullAdapterRegistry registry = new GisDevicePullAdapterRegistry(List.of(pmc));

        assertThat(registry.getRequired("PMC")).isSameAs(pmc);
        assertThat(registry.find("PMC")).contains(pmc);
        assertThat(registry.supports("PMC")).isTrue();
    }

    /**
     * 协议编码为空白或未注册时不返回适配器。
     */
    @Test
    void returnsEmptyOrThrowsForUnregisteredProtocol() {
        GisDevicePullAdapterRegistry registry = new GisDevicePullAdapterRegistry(List.of(new PmcAdapter()));

        assertThat(registry.find(null)).isEmpty();
        assertThat(registry.find("  ")).isEmpty();
        assertThat(registry.find("MODBUS")).isEmpty();
        assertThat(registry.supports("MODBUS")).isFalse();
        assertThat(registry.listCandidates("MODBUS")).isEmpty();
        assertThatThrownBy(() -> registry.getRequired("MODBUS"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("未注册设备拉取适配器");
    }

    /**
     * 同一协议注册多个适配器时按优先级选定，且结果与传入顺序无关。
     *
     * <p>这一点很重要：Spring 发现 Bean 的顺序会随环境变化，若注册表不自己定序，
     * 同一个协议在不同环境可能落到不同的适配器上。</p>
     */
    @Test
    void picksHighestPriorityRegardlessOfRegistrationOrder() {
        HighPriorityAdapter high = new HighPriorityAdapter();
        LowPriorityAdapter low = new LowPriorityAdapter();

        assertThat(new GisDevicePullAdapterRegistry(List.of(low, high)).getRequired("PMC")).isSameAs(high);
        assertThat(new GisDevicePullAdapterRegistry(List.of(high, low)).getRequired("PMC")).isSameAs(high);
    }

    /**
     * 优先级相同时按类名定序，结果稳定。
     */
    @Test
    void breaksPriorityTiesByClassName() {
        SameOrderAAdapter adapterA = new SameOrderAAdapter();
        SameOrderBAdapter adapterB = new SameOrderBAdapter();

        assertThat(new GisDevicePullAdapterRegistry(List.of(adapterB, adapterA)).getRequired("PMC"))
            .isSameAs(adapterA);
        assertThat(new GisDevicePullAdapterRegistry(List.of(adapterA, adapterB)).listCandidates("PMC"))
            .containsExactly(adapterA, adapterB);
    }

    /**
     * 适配器协议编码不能为空。
     */
    @Test
    void rejectsBlankAdapterCode() {
        assertThatThrownBy(() -> new GisDevicePullAdapterRegistry(List.of(new BlankCodeAdapter())))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("拉取适配器协议编码不能为空");
    }

    /**
     * 空适配器列表是合法的，只是没有任何协议可分发。
     */
    @Test
    void toleratesEmptyAdapterList() {
        GisDevicePullAdapterRegistry registry = new GisDevicePullAdapterRegistry(List.of());

        assertThat(registry.list()).isEmpty();
        assertThat(registry.supports("PMC")).isFalse();
    }

    // ------------------------------------------------------------------ 测试用适配器

    /**
     * 协议适配器测试替身。
     */
    private abstract static class StubAdapter implements IGisDevicePullAdapter {

        @Override
        public String code() {
            return "PMC";
        }

        @Override
        public String name() {
            return "测试适配器";
        }

        @Override
        public List<GisDevicePullReading> fetch(GisDevicePullContext context) {
            return List.of();
        }
    }

    /**
     * 唯一协议适配器。
     */
    private static class PmcAdapter extends StubAdapter {
    }

    /**
     * 高优先级适配器。
     */
    @Order(10)
    private static class HighPriorityAdapter extends StubAdapter {
    }

    /**
     * 低优先级适配器。
     */
    @Order(Ordered.LOWEST_PRECEDENCE)
    private static class LowPriorityAdapter extends StubAdapter {
    }

    /**
     * 与 {@link SameOrderBAdapter} 同优先级的适配器，类名靠前。
     */
    @Order(50)
    private static class SameOrderAAdapter extends StubAdapter {
    }

    /**
     * 与 {@link SameOrderAAdapter} 同优先级的适配器，类名靠后。
     */
    @Order(50)
    private static class SameOrderBAdapter extends StubAdapter {
    }

    /**
     * 协议编码为空的适配器。
     */
    private static class BlankCodeAdapter implements IGisDevicePullAdapter {

        @Override
        public String code() {
            return " ";
        }

        @Override
        public String name() {
            return "非法适配器";
        }

        @Override
        public List<GisDevicePullReading> fetch(GisDevicePullContext context) {
            return List.of();
        }
    }
}
