package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * FBOX控制指令遥测状态确认器。
 *
 * @author Liu Hao
 */
@Component
public class GisFboxCommandStateConfirmer {
    private final GisControlCommandMapper commandMapper;
    private final GisControlCommandOutboxMapper outboxMapper;
    private final JsonMapper jsonMapper;

    @Autowired
    public GisFboxCommandStateConfirmer(GisControlCommandMapper commandMapper,
                                        GisControlCommandOutboxMapper outboxMapper) {
        this(commandMapper, outboxMapper, JsonMapper.builder().build());
    }

    public GisFboxCommandStateConfirmer(GisControlCommandMapper commandMapper,
                                        GisControlCommandOutboxMapper outboxMapper, JsonMapper jsonMapper) {
        this.commandMapper = commandMapper;
        this.outboxMapper = outboxMapper;
        this.jsonMapper = jsonMapper;
    }

    /** 根据最新遥测指标确认设备动作是否完成。 */
    public boolean confirm(Long deviceId, Map<String, String> metrics, LocalDateTime collectTime) {
        if (deviceId == null || metrics == null || collectTime == null) return false;
        for (GisControlCommandOutbox outbox : outboxMapper.selectWaitingForState(deviceId, 100)) {
            if (outbox.getPublishedTime() != null && collectTime.isBefore(outbox.getPublishedTime())) continue;
            if (!matches(outbox.getPayload(), metrics)) continue;
            outbox.setExecuteStatus(GisControlOutboxStatusEnum.SUCCESS.getCode());
            outboxMapper.updateById(outbox);
            GisControlCommand command = new GisControlCommand();
            command.setCommandId(outbox.getCommandId());
            command.setExecuteStatus(GisControlExecuteStatusEnum.SUCCESS.getCode());
            command.setExecuteResult("设备状态已确认");
            command.setFeedbackTime(LocalDateTime.now());
            commandMapper.updateById(command);
            return true;
        }
        return false;
    }

    private boolean matches(String payload, Map<String, String> metrics) {
        try {
            JsonNode root = jsonMapper.readTree(payload);
            if (root.path("remote_open").asInt(0) == 1) return "1".equals(metrics.get("status"));
            if (root.path("remote_ascent").asInt(0) == 1) return "1".equals(metrics.get("ascending_state"));
            if (root.path("remote_descent").asInt(0) == 1) return "1".equals(metrics.get("descending_state"));
            if (root.path("remote_stop").asInt(0) == 1) {
                return "0".equals(metrics.get("status"))
                    || ("0".equals(metrics.get("ascending_state")) && "0".equals(metrics.get("descending_state")));
            }
        } catch (RuntimeException ignored) {
            // 非FBOX载荷不参与状态确认。
        }
        return false;
    }
}
