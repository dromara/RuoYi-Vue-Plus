package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT Java注释规范测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttCommentPolicyTest {

    private static final List<String> DOMAIN_TYPES = List.of(
        "GisMqttTopicRule", "GisMqttMetricMapping", "GisMqttCommandMapping", "GisMqttMessageLog",
        "GisControlCommandOutbox", "GisControlCommandReply"
    );

    private static final List<ParameterRequirement> PARAMETER_REQUIREMENTS = List.of(
        requirement("mqtt/command/GisMqttCommandPublisher.java", "public GisMqttCommandPublisher(", 1,
            "outboxMapper", "publishPort"),
        requirement("mqtt/command/GisMqttCommandPublisher.java", "public GisMqttCommandPublisher(", 2,
            "outboxMapper", "publishPort", "metrics"),
        requirement("mqtt/command/GisMqttCommandPublisher.java", "public GisMqttCommandPublisher(", 3,
            "outboxMapper", "client", "metrics"),
        requirement("mqtt/command/GisMqttCommandPublisher.java", "public boolean publish(", 1, "outbox"),
        requirement("mqtt/command/GisMqttCommandReplyConsumer.java", "public GisMqttCommandReplyConsumer(", 1,
            "commandMapper", "replyMapper", "outboxMapper", "adapter"),
        requirement("mqtt/command/GisMqttCommandReplyConsumer.java", "public GisMqttCommandReplyConsumer(", 2,
            "commandMapper", "replyMapper", "outboxMapper", "adapter", "metrics"),
        requirement("mqtt/command/GisMqttCommandReplyConsumer.java", "public boolean consume(", 1,
            "deviceId", "topic", "payload"),
        requirement("mqtt/command/GisMqttCommandOutboxScheduler.java", "public GisMqttCommandOutboxScheduler(", 1,
            "outboxMapper", "commandMapper", "publisher", "metrics"),
        requirement("mqtt/command/GisMqttCommandOutboxScheduler.java", "public GisMqttCommandOutboxScheduler(", 2,
            "outboxMapper", "commandMapper", "publisher", "maxRetryCount"),
        requirement("mqtt/command/GisMqttCommandOutboxScheduler.java", "public GisMqttCommandOutboxScheduler(", 3,
            "outboxMapper", "commandMapper", "publisher", "maxRetryCount", "metrics"),
        requirement("mqtt/service/impl/GisMqttTelemetryServiceImpl.java", "public GisMqttTelemetryServiceImpl(", 1,
            "adapterRegistry", "monitorDeviceMapper", "messageLogService", "rawDataMapper", "monitorDataWriteService"),
        requirement("mqtt/service/impl/GisMqttTelemetryServiceImpl.java", "public GisMqttTelemetryServiceImpl(", 2,
            "adapterRegistry", "monitorDeviceMapper", "messageLogService", "rawDataMapper", "monitorDataWriteService",
            "metrics"),
        requirement("mqtt/service/impl/GisMqttMessageLogServiceImpl.java", "public GisMqttMessageLog save(", 1,
            "messageLog"),
        requirement("mqtt/service/impl/GisMqttMessageLogServiceImpl.java", "public void updateStatus(", 1,
            "messageLog"),
        requirement("mqtt/adapter/GisMqttProtocolException.java", "public GisMqttProtocolException(String message)", 1,
            "message"),
        requirement("mqtt/adapter/GisMqttProtocolException.java",
            "public GisMqttProtocolException(String message, Throwable cause)", 1, "message", "cause"),
        requirement("mqtt/auth/GisMqttAclService.java", "public record AuthRequest(", 1,
            "username", "password", "clientId"),
        requirement("mqtt/auth/GisMqttAclService.java", "public record AuthResponse(", 1, "result"),
        requirement("mqtt/auth/GisMqttAclService.java", "public record AclRequest(", 1,
            "username", "clientId", "action", "topic"),
        requirement("mqtt/auth/GisMqttAclService.java", "public record AclResponse(", 1, "result"),
        requirement("mqtt/status/GisMqttDeviceStatusConsumer.java", "public record StatusEvent(", 1,
            "event", "username", "eventTime"),
        requirement("mqtt/router/GisMqttTopicMatcher.java", "public record Rule(", 1,
            "template", "messageType", "adapterCode", "segments", "multiLevelWildcard"),
        requirement("mqtt/model/GisMqttDeviceContext.java", "public record GisMqttDeviceContext(", 1,
            "deviceCode", "messageType", "adapterCode", "topic"),
        requirement("mqtt/model/GisMqttTelemetryMessage.java", "public record GisMqttTelemetryMessage(", 1,
            "deviceCode", "collectTime", "metrics", "messageId"),
        requirement("mqtt/model/GisMqttCommandMessage.java", "public record GisMqttCommandMessage(", 1,
            "messageId", "topic", "payload"),
        requirement("mqtt/model/GisMqttReplyMessage.java", "public record GisMqttReplyMessage(", 1,
            "messageId", "success", "reason")
    );

    /**
     * 校验MQTT范围内所有Java类型均声明统一作者。
     *
     * @throws Exception 读取源码失败时抛出
     */
    @Test
    void mqttTypesDeclareLiuHaoAsAuthor() throws Exception {
        for (Path source : mqttJavaSources()) {
            assertThat(Files.readString(source))
                .as("MQTT类型缺少@author Liu Hao: %s", relativeToRepository(source))
                .contains("@author Liu Hao");
        }
    }

    /**
     * 校验MQTT带参公共API说明每个参数的业务含义。
     *
     * @throws Exception 读取源码失败时抛出
     */
    @Test
    void mqttPublicApisDocumentEveryParameter() throws Exception {
        Path javaRoot = repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
        for (ParameterRequirement requirement : PARAMETER_REQUIREMENTS) {
            String source = Files.readString(javaRoot.resolve(requirement.relativePath()));
            int declaration = occurrenceIndex(source, requirement.declarationMarker(), requirement.occurrence());
            assertThat(declaration).as("未找到方法声明: %s", requirement).isGreaterThanOrEqualTo(0);
            String javaDoc = precedingJavaDoc(source, declaration);
            for (String parameter : requirement.parameters()) {
                assertThat(javaDoc)
                    .as("方法参数缺少JavaDoc说明: %s#%s", requirement.relativePath(), parameter)
                    .contains("@param " + parameter);
            }
        }
    }

    /**
     * 收集本次MQTT功能范围内的Java源文件。
     *
     * @return Java源文件列表
     * @throws IOException 遍历源码目录失败时抛出
     */
    private List<Path> mqttJavaSources() throws IOException {
        Path gisRoot = repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/src");
        List<Path> sources = new ArrayList<>();
        collectJavaSources(gisRoot.resolve("main/java/org/dromara/gis/mqtt"), sources);
        collectJavaSources(gisRoot.resolve("test/java/org/dromara/gis/mqtt"), sources);
        for (String type : DOMAIN_TYPES) {
            sources.add(gisRoot.resolve("main/java/org/dromara/gis/domain/" + type + ".java"));
            sources.add(gisRoot.resolve("main/java/org/dromara/gis/domain/bo/" + type + "Bo.java"));
            sources.add(gisRoot.resolve("main/java/org/dromara/gis/domain/vo/" + type + "Vo.java"));
            sources.add(gisRoot.resolve("main/java/org/dromara/gis/mapper/" + type + "Mapper.java"));
        }
        sources.add(gisRoot.resolve("test/java/org/dromara/gis/GisMqttSqlPolicyTest.java"));
        return sources;
    }

    /**
     * 遍历目录并收集Java源文件。
     *
     * @param directory 源码目录
     * @param sources Java源文件结果集合
     * @throws IOException 遍历目录失败时抛出
     */
    private void collectJavaSources(Path directory, List<Path> sources) throws IOException {
        try (var paths = Files.walk(directory)) {
            paths.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".java"))
                .forEach(sources::add);
        }
    }

    /**
     * 获取方法声明前最近的JavaDoc。
     *
     * @param source 完整Java源码
     * @param declaration 方法声明起始位置
     * @return 方法JavaDoc，不存在时返回空字符串
     */
    private String precedingJavaDoc(String source, int declaration) {
        int end = source.lastIndexOf("*/", declaration);
        int start = end < 0 ? -1 : source.lastIndexOf("/**", end);
        return start < 0 ? "" : source.substring(start, end + 2);
    }

    /**
     * 查找文本中指定序号的声明位置。
     *
     * @param source 完整Java源码
     * @param marker 声明定位文本
     * @param occurrence 从1开始的出现序号
     * @return 声明起始位置，不存在时返回-1
     */
    private int occurrenceIndex(String source, String marker, int occurrence) {
        int index = -1;
        for (int current = 0; current < occurrence; current++) {
            index = source.indexOf(marker, index + 1);
            if (index < 0) {
                return -1;
            }
        }
        return index;
    }

    /**
     * 将源码路径转换为仓库相对路径。
     *
     * @param source 源码绝对路径
     * @return 仓库相对路径
     */
    private Path relativeToRepository(Path source) {
        return repositoryRoot().relativize(source);
    }

    /**
     * 查找仓库根目录。
     *
     * @return 仓库根目录
     */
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

    private static ParameterRequirement requirement(String relativePath, String declarationMarker, int occurrence,
                                                    String... parameters) {
        return new ParameterRequirement(relativePath, declarationMarker, occurrence, List.of(parameters));
    }

    private record ParameterRequirement(String relativePath, String declarationMarker, int occurrence,
                                        List<String> parameters) {
    }
}
