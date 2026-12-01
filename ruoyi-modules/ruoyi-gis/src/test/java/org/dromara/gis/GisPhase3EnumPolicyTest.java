package org.dromara.gis;

import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.enums.GisDeviceAccessProtocolEnum;
import org.dromara.gis.enums.GisDeviceAuthTypeEnum;
import org.dromara.gis.enums.GisDeviceCollectModeEnum;
import org.dromara.gis.enums.GisDeviceProtocolTypeEnum;
import org.dromara.gis.enums.GisMqttMessageTypeEnum;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisMonitorDataStatusEnum;
import org.dromara.gis.enums.GisWarningLevelEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期枚举契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3EnumPolicyTest {

    /**
     * 校验三期关键枚举编码。
     */
    @Test
    void phase3EnumsAcceptExpectedValuesAndRejectUnknownValues() {
        assertThat(GisDeviceProtocolTypeEnum.isValid("HJ212")).isTrue();
        assertThat(GisDeviceProtocolTypeEnum.isValid("SL651")).isTrue();

        assertThat(GisDeviceAccessProtocolEnum.isValid("MQTT")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("ModbusTCP")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("HJ212")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("SL651")).isTrue();
        assertThat(GisDeviceAccessProtocolEnum.isValid("UNKNOWN")).isFalse();

        assertThat(GisDeviceAuthTypeEnum.isValid("PASSWORD")).isTrue();

        assertThat(GisDeviceCollectModeEnum.isValid("MANUAL")).isTrue();
        assertThat(GisDeviceCollectModeEnum.isValid("SIMULATE")).isTrue();

        assertThat(GisMonitorDataSourceTypeEnum.isValid("MANUAL")).isTrue();
        assertThat(GisMonitorDataSourceTypeEnum.isValid("SIMULATE")).isTrue();
        assertThat(GisMonitorDataSourceTypeEnum.isValid("HJ212")).isTrue();
        assertThat(GisMonitorDataSourceTypeEnum.isValid("SL651")).isTrue();
        assertThat(GisMonitorDataStatusEnum.isValid("NORMAL")).isTrue();
        assertThat(GisMonitorDataStatusEnum.isValid("EXCEEDED")).isTrue();

        assertThat(GisWarningLevelEnum.isValid("LEVEL_1")).isTrue();
        assertThat(GisWarningStatusEnum.isValid("PENDING")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("PENDING")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("REPLIED")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("WAITING_STATE")).isTrue();
        assertThat(GisControlExecuteStatusEnum.isValid("SUCCESS")).isTrue();
        assertThat(GisControlOutboxStatusEnum.isValid("WAITING_STATE")).isTrue();
        assertThat(GisControlOutboxStatusEnum.isValid("UNKNOWN")).isFalse();

        assertThat(GisMqttMessageTypeEnum.isValid("TELEMETRY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isValid("SERVER_REPLY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isValid("REPLY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isValid("CONTROL_REPLY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isValid("UNKNOWN")).isFalse();
        assertThat(GisMqttMessageTypeEnum.isTelemetry("TELEMETRY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isReply("CONTROL_REPLY")).isTrue();
        assertThat(GisMqttMessageTypeEnum.isReply("TELEMETRY")).isFalse();
    }
}
