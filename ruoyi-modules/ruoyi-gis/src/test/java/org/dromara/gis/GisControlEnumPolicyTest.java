package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS控制指令枚举使用策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisControlEnumPolicyTest {

    @Test
    void outboxStatusEnumDefinesAllTransportLifecycleCodes() throws Exception {
        assertThat(GisControlOutboxStatusEnum.values())
            .extracting(Enum::name)
            .contains("PENDING", "SENT", "WAITING_STATE", "SUCCESS", "FAILED", "TIMEOUT", "CANCELED");
    }

    @Test
    void controlProductionCodeUsesEnumsInsteadOfBusinessCodeLiterals() throws Exception {
        Path root = repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
        List<String> files = List.of(
            "service/impl/GisControlCommandServiceImpl.java",
            "mqtt/command/GisFboxMqttCommandFactory.java",
            "mapper/GisControlCommandOutboxMapper.java",
            "mqtt/command/GisMqttCommandPublisher.java",
            "mqtt/command/GisMqttCommandOutboxScheduler.java",
            "mqtt/command/GisMqttCommandReplyConsumer.java",
            "mqtt/command/GisFboxCommandStateConfirmer.java");
        for (String file : files) {
            String source = Files.readString(root.resolve(file));
            assertThat(source).as(file)
                .doesNotContain("\"PENDING\"", "\"SENT\"", "\"REPLIED\"", "\"WAITING_STATE\"",
                    "\"SUCCESS\"", "\"FAILED\"", "\"TIMEOUT\"", "\"CANCELED\"",
                    "\"OFFLINE\"", "\"FAULT\"", "\"GATE\"", "\"PUMP_STATION\"",
                    "\"FLEXEM\"", "\"OPEN\"", "\"CLOSE\"", "\"START\"", "\"STOP\"");
        }
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
