package org.dromara.gis.mqtt;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT 与 EMQX 认证边界策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttAuthBoundaryPolicyTest {

    @Test
    void removesGisHttpAuthenticationAndAclImplementation() {
        assertThat(source("src/main/java/org/dromara/gis/mqtt/auth/GisMqttAclService.java")).doesNotExist();
        assertThat(source("src/main/java/org/dromara/gis/mqtt/auth/GisMqttAuthController.java")).doesNotExist();
        assertThat(source("src/test/java/org/dromara/gis/mqtt/auth/GisMqttAclServiceTest.java")).doesNotExist();
    }

    @Test
    void exposesOnlyIndependentStatusEventController() throws Exception {
        Path controller = source("src/main/java/org/dromara/gis/mqtt/status/GisMqttStatusController.java");
        assertThat(controller).exists();
        String source = Files.readString(controller);
        assertThat(source).contains("@RequestMapping(\"/gis/mqtt\")")
            .contains("@SaIgnore")
            .contains("@PostMapping(\"/status-event\")")
            .contains("statusConsumer.onEvent(event)")
            .doesNotContain("/auth")
            .doesNotContain("/acl");
    }

    private Path source(String relativePath) {
        return repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/" + relativePath);
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null && !Files.exists(current.resolve(".git"))) {
            current = current.getParent();
        }
        return current;
    }
}
