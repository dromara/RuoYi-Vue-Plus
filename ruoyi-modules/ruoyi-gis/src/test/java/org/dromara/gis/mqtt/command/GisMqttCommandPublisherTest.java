package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * MQTT控制指令发布器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttCommandPublisherTest {
    @Test void publishSuccessOnlyChangesTransportState() {
        GisControlCommandOutboxMapper mapper = mock(GisControlCommandOutboxMapper.class);
        GisMqttCommandPublisher publisher = new GisMqttCommandPublisher(mapper, (GisMqttPublishPort) (t, p, q) -> true);
        GisControlCommandOutbox outbox = pending();
        assertThat(publisher.publish(outbox)).isTrue();
        assertThat(outbox.getExecuteStatus()).isEqualTo("SENT");
        verify(mapper).updateById(outbox);
    }
    private GisControlCommandOutbox pending() { GisControlCommandOutbox value = new GisControlCommandOutbox(); value.setExecuteStatus("PENDING"); value.setQos(1); value.setTopic("a"); value.setPayload("{}"); return value; }
}
