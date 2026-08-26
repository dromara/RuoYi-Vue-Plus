package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.GisMqttTopicRule;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.control.state.GisDeviceStateConfirmationAdapterRegistry;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.dromara.gis.service.cache.GisMqttTopicRuleCacheService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS设备协议配置Service契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceProtocolConfigServiceTest.TestConfig.class)
class GisDeviceProtocolConfigServiceTest {

    @Autowired
    private GisDeviceControlActionMapper actionMapper;

    @Autowired
    private GisMqttTopicRuleMapper topicRuleMapper;

    @Autowired
    private GisDeviceControlActionServiceImpl actionService;

    @Autowired
    private GisMqttTopicRuleServiceImpl topicRuleService;

    @Autowired
    private GisMqttTopicRuleCacheService topicRuleCacheService;

    /** 重置测试间共享的Mapper模拟。 */
    @BeforeEach
    void resetMappers() {
        reset(actionMapper, topicRuleMapper, topicRuleCacheService);
    }

    @Test
    void actionConfigurationRequiresCodeNameAdapterAndRequestTemplate() {
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionCode("CUSTOM_OPEN");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("动作名称");
    }

    @Test
    void actionConfigurationAppliesDefaultsAndPersistsOpaqueActionCode() {
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(101L);
            return 1;
        });
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionCode("VALVE_OPEN_CUSTOM");
        bo.setActionName("现场开阀");
        bo.setAdapterCode("HJ212_CUSTOM");
        bo.setRequestTemplate("CN=2011;CP=&&Param&&");

        assertThat(actionService.insertByBo(bo)).isTrue();
        ArgumentCaptor<GisDeviceControlAction> captor = ArgumentCaptor.forClass(GisDeviceControlAction.class);
        verify(actionMapper).insert(captor.capture());
        GisDeviceControlAction saved = captor.getValue();
        assertThat(saved.getActionCode()).isEqualTo("VALVE_OPEN_CUSTOM");
        assertThat(saved.getPriority()).isZero();
        assertThat(saved.getStateConfirmationRequired()).isEqualTo("1");
        assertThat(saved.getStatus()).isEqualTo("0");
    }

    @Test
    void actionConfigurationRejectsMissingStateConfirmationAdapterWhenRequired() {
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionCode("VALVE_OPEN_CONFIRMED");
        bo.setActionName("现场开阀确认");
        bo.setAdapterCode("HJ212_CUSTOM");
        bo.setRequestTemplate("CN=2011;CP=&&Param&&");
        bo.setStateConfirmationRequired("0");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认适配器");
    }

    @Test
    void actionConfigurationRejectsDuplicateActionCode() {
        when(actionMapper.existsByActionCode("VALVE_OPEN_CUSTOM", null)).thenReturn(true);
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionCode("VALVE_OPEN_CUSTOM");
        bo.setActionName("现场开阀");
        bo.setAdapterCode("HJ212_CUSTOM");
        bo.setRequestTemplate("CN=2011;CP=&&Param&&");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("动作编码已存在");
    }

    @Test
    void actionConfigurationRejectsDuplicateActionCodeOnUpdate() {
        when(actionMapper.existsByActionCode("VALVE_OPEN_CUSTOM", 101L)).thenReturn(true);
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionConfigId(101L);
        bo.setActionCode("VALVE_OPEN_CUSTOM");
        bo.setActionName("现场开阀");
        bo.setAdapterCode("HJ212_CUSTOM");
        bo.setRequestTemplate("CN=2011;CP=&&Param&&");

        assertThatThrownBy(() -> actionService.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("动作编码已存在");
    }

    @Test
    void mqttTopicRuleRejectsInvalidWildcardPlacement() {
        GisMqttTopicRuleBo bo = new GisMqttTopicRuleBo();
        bo.setRuleName("错误规则");
        bo.setTopicTemplate("telemetry/#/extra");
        bo.setMessageType("TELEMETRY");
        bo.setAdapterCode("GENERIC_JSON");

        assertThatThrownBy(() -> topicRuleService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("通配符");
    }

    @Test
    void mqttTopicRulePersistsValidDeviceCodeTemplate() {
        when(topicRuleMapper.insert(any(GisMqttTopicRule.class))).thenAnswer(invocation -> {
            GisMqttTopicRule entity = invocation.getArgument(0);
            entity.setRuleId(202L);
            return 1;
        });
        GisMqttTopicRuleBo bo = new GisMqttTopicRuleBo();
        bo.setRuleName("设备遥测");
        bo.setTopicTemplate("device/{deviceCode}/telemetry/+");
        bo.setMessageType("TELEMETRY");
        bo.setAdapterCode("GENERIC_JSON");

        assertThat(topicRuleService.insertByBo(bo)).isTrue();
        ArgumentCaptor<GisMqttTopicRule> captor = ArgumentCaptor.forClass(GisMqttTopicRule.class);
        verify(topicRuleMapper).insert(captor.capture());
        GisMqttTopicRule saved = captor.getValue();
        assertThat(saved.getTopicTemplate()).isEqualTo("device/{deviceCode}/telemetry/+");
        assertThat(saved.getPriority()).isEqualTo(100);
        assertThat(saved.getStatus()).isEqualTo("0");
        verify(topicRuleCacheService).clearAll();
    }

    /** 测试所需最小Spring上下文。 */
    @Configuration
    static class TestConfig {

        /** 提供动作配置Mapper模拟。 */
        @Bean
        GisDeviceControlActionMapper actionMapper() {
            return mock(GisDeviceControlActionMapper.class);
        }

        /** 提供Topic规则Mapper模拟。 */
        @Bean
        GisMqttTopicRuleMapper topicRuleMapper() {
            return mock(GisMqttTopicRuleMapper.class);
        }

        /** 提供Topic规则缓存Service模拟。 */
        @Bean
        GisMqttTopicRuleCacheService topicRuleCacheService() {
            return mock(GisMqttTopicRuleCacheService.class);
        }

        /** 提供状态确认适配器注册表模拟。 */
        @Bean
        GisDeviceStateConfirmationAdapterRegistry stateConfirmationAdapterRegistry() {
            return mock(GisDeviceStateConfirmationAdapterRegistry.class);
        }

        /** 提供动作配置Service。 */
        @Bean
        GisDeviceControlActionServiceImpl actionService(GisDeviceControlActionMapper actionMapper,
                                                        GisDeviceStateConfirmationAdapterRegistry stateConfirmationAdapterRegistry) {
            return new GisDeviceControlActionServiceImpl(actionMapper, stateConfirmationAdapterRegistry);
        }

        /** 提供Topic规则Service。 */
        @Bean
        GisMqttTopicRuleServiceImpl topicRuleService(GisMqttTopicRuleMapper topicRuleMapper,
                                                     GisMqttTopicRuleCacheService topicRuleCacheService) {
            return new GisMqttTopicRuleServiceImpl(topicRuleMapper, topicRuleCacheService);
        }

        /** 注入静态Spring工具所需上下文。 */
        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        /** 提供测试转换器。 */
        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
