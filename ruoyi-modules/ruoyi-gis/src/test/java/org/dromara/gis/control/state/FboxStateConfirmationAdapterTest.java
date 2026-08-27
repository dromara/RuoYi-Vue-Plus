package org.dromara.gis.control.state;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * FBOX状态确认适配器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class FboxStateConfirmationAdapterTest {

    private final FboxStateConfirmationAdapter adapter = new FboxStateConfirmationAdapter();

    @Test
    void pumpStartConfirmedWhenPumpStatusRunning() {
        GisStateConfirmationContext context = context("PUMP_START", "{\"remote_open\":1}", Map.of("PUMP_STATUS", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void pumpStopConfirmedWhenPumpStatusStopped() {
        GisStateConfirmationContext context = context("PUMP_STOP", "{\"remote_stop\":1}", Map.of("PUMP_STATUS", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void gateAscentConfirmedWhenAscendingStateRising() {
        GisStateConfirmationContext context = context("GATE_ASCENT", "{\"remote_ascent\":1}",
            Map.of("GATE_ASCENDING_STATE", "1", "GATE_DESCENDING_STATE", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void gateStopConfirmedWhenBothGateStatesStopped() {
        GisStateConfirmationContext context = context("GATE_STOP", "{\"remote_stop\":1}",
            Map.of("GATE_ASCENDING_STATE", "0", "GATE_DESCENDING_STATE", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void gateDescentConfirmedWhenDescendingStateLowering() {
        GisStateConfirmationContext context = context("GATE_DESCENT", "{\"remote_descent\":1}",
            Map.of("GATE_DESCENDING_STATE", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void missingIndicatorKeepsPending() {
        GisStateConfirmationContext context = context("PUMP_START", "{\"remote_open\":1}", Map.of());
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.PENDING);
    }

    @Test
    void targetNotReachedIsRejected() {
        GisStateConfirmationContext context = context("PUMP_START", "{\"remote_open\":1}", Map.of("PUMP_STATUS", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void illegalIndicatorValueIsRejected() {
        GisStateConfirmationContext context = context("PUMP_START", "{\"remote_open\":1}", Map.of("PUMP_STATUS", "2"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void unknownActionOrMissingRemoteKeyIsRejected() {
        assertThat(adapter.confirm(context("UNKNOWN", "{\"remote_open\":1}", Map.of())).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
        assertThat(adapter.confirm(context("PUMP_START", "{}", Map.of("PUMP_STATUS", "1"))).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void actionAndPayloadMismatchIsRejected() {
        GisStateConfirmationContext context = context("PUMP_START", "{\"remote_stop\":1}", Map.of("PUMP_STATUS", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    private GisStateConfirmationContext context(String actionCode, String requestPayload,
                                                Map<String, String> metrics) {
        return new GisStateConfirmationContext(1L, actionCode, "{}", requestPayload, "{}",
            metrics, LocalDateTime.now(), LocalDateTime.now(), null);
    }
}
