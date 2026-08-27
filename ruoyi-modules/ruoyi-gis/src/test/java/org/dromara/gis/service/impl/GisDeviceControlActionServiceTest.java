package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.control.state.GisDeviceStateConfirmationAdapterRegistry;
import org.dromara.gis.control.state.IGisDeviceStateConfirmationAdapter;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备控制动作配置Service回执规则校验测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
@SpringJUnitConfig(GisDeviceProtocolConfigServiceTest.TestConfig.class)
class GisDeviceControlActionServiceTest {

    @Autowired
    private GisDeviceControlActionMapper actionMapper;

    @Autowired
    private GisDeviceControlActionServiceImpl actionService;

    @Autowired
    private GisDeviceStateConfirmationAdapterRegistry stateConfirmationAdapterRegistry;

    /** 重置测试间共享的Mapper模拟。 */
    @BeforeEach
    void resetMappers() {
        reset(actionMapper, stateConfirmationAdapterRegistry);
    }

    @Test
    void structurallyInvalidReplyRuleIsRejected() {
        GisDeviceControlActionBo bo = baseBo();
        bo.setReplyRule("{\"success\":{\"operator\":\"IN\"}}");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("回执规则格式不合法");
    }

    @Test
    void nonJsonReplyRuleIsRejected() {
        GisDeviceControlActionBo bo = baseBo();
        bo.setReplyRule("{not-json");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("回执规则");
    }

    @Test
    void wellFormedReplyRuleIsPersisted() {
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(201L);
            return 1;
        });
        String rule = """
            {"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]},
             "responseCodePointer":"/flexem_error_code","reasonPointer":"/flexem_message"}
            """;
        GisDeviceControlActionBo bo = baseBo();
        bo.setReplyRule(rule);

        assertThat(actionService.insertByBo(bo)).isTrue();
        ArgumentCaptor<GisDeviceControlAction> captor = ArgumentCaptor.forClass(GisDeviceControlAction.class);
        verify(actionMapper).insert(captor.capture());
        assertThat(captor.getValue().getReplyRule()).contains("\"operator\":\"IN\"");
    }

    @Test
    void unregisteredStateConfirmationAdapterCodeIsRejected() {
        when(stateConfirmationAdapterRegistry.getRequired("UNKNOWN_STATE"))
            .thenThrow(new ServiceException("状态确认适配器未注册: UNKNOWN_STATE"));
        GisDeviceControlActionBo bo = baseBo();
        bo.setStateConfirmationRequired("0");
        bo.setStateConfirmationAdapterCode("UNKNOWN_STATE");

        assertThatThrownBy(() -> actionService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认适配器未注册");
    }

    @Test
    void registeredStateConfirmationAdapterCodePassesWhenRequired() {
        when(stateConfirmationAdapterRegistry.getRequired("FBOX_STATE_CONFIRM"))
            .thenReturn(mock(IGisDeviceStateConfirmationAdapter.class));
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(202L);
            return 1;
        });
        GisDeviceControlActionBo bo = baseBo();
        bo.setStateConfirmationRequired("0");
        bo.setStateConfirmationAdapterCode("FBOX_STATE_CONFIRM");

        assertThat(actionService.insertByBo(bo)).isTrue();
        verify(stateConfirmationAdapterRegistry).getRequired("FBOX_STATE_CONFIRM");
    }

    @Test
    void stateConfirmationNotRequiredAllowsBlankAdapterCode() {
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(203L);
            return 1;
        });
        GisDeviceControlActionBo bo = baseBo();
        bo.setStateConfirmationRequired("1");

        assertThat(actionService.insertByBo(bo)).isTrue();
        verify(stateConfirmationAdapterRegistry, never()).getRequired(any());
    }

    @Test
    void expressionAdapterRequiresWellFormedStateConfirmationRule() {
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(204L);
            return 1;
        });
        when(stateConfirmationAdapterRegistry.getRequired("METRIC_EXPRESSION_CONFIRM"))
            .thenReturn(mock(IGisDeviceStateConfirmationAdapter.class));

        GisDeviceControlActionBo blankRule = baseBo();
        blankRule.setStateConfirmationRequired("0");
        blankRule.setStateConfirmationAdapterCode("METRIC_EXPRESSION_CONFIRM");
        blankRule.setStateConfirmationRule("");

        assertThatThrownBy(() -> actionService.insertByBo(blankRule))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认规则表达式格式不合法");

        GisDeviceControlActionBo invalidRule = baseBo();
        invalidRule.setStateConfirmationRequired("0");
        invalidRule.setStateConfirmationAdapterCode("METRIC_EXPRESSION_CONFIRM");
        invalidRule.setStateConfirmationRule("{not-json");

        assertThatThrownBy(() -> actionService.insertByBo(invalidRule))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认规则表达式格式不合法");
    }

    @Test
    void expressionAdapterPersistsWellFormedStateConfirmationRule() {
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(205L);
            return 1;
        });
        when(stateConfirmationAdapterRegistry.getRequired("METRIC_EXPRESSION_CONFIRM"))
            .thenReturn(mock(IGisDeviceStateConfirmationAdapter.class));
        String rule = "{\"combine\":\"AND\",\"conditions\":[{\"metric\":\"PUMP_STATUS\",\"operator\":\"EQ\",\"value\":\"1\"}]}";
        GisDeviceControlActionBo bo = baseBo();
        bo.setStateConfirmationRequired("0");
        bo.setStateConfirmationAdapterCode("METRIC_EXPRESSION_CONFIRM");
        bo.setStateConfirmationRule(rule);

        assertThat(actionService.insertByBo(bo)).isTrue();
        ArgumentCaptor<GisDeviceControlAction> captor = ArgumentCaptor.forClass(GisDeviceControlAction.class);
        verify(actionMapper).insert(captor.capture());
        assertThat(captor.getValue().getStateConfirmationRule()).contains("\"operator\":\"EQ\"");
    }

    @Test
    void nonExpressionAdapterAllowsBlankRule() {
        when(stateConfirmationAdapterRegistry.getRequired("FBOX_STATE_CONFIRM"))
            .thenReturn(mock(IGisDeviceStateConfirmationAdapter.class));
        when(actionMapper.insert(any(GisDeviceControlAction.class))).thenAnswer(invocation -> {
            GisDeviceControlAction entity = invocation.getArgument(0);
            entity.setActionConfigId(206L);
            return 1;
        });
        GisDeviceControlActionBo bo = baseBo();
        bo.setStateConfirmationRequired("0");
        bo.setStateConfirmationAdapterCode("FBOX_STATE_CONFIRM");

        assertThat(actionService.insertByBo(bo)).isTrue();
    }

    private GisDeviceControlActionBo baseBo() {
        GisDeviceControlActionBo bo = new GisDeviceControlActionBo();
        bo.setActionCode("VALVE_OPEN_RULE");
        bo.setActionName("规则校验开阀");
        bo.setAdapterCode("HJ212_CUSTOM");
        bo.setRequestTemplate("CN=2011;CP=&&Param&&");
        return bo;
    }
}
