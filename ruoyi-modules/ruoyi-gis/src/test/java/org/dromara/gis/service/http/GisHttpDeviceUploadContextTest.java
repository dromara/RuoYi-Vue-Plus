package org.dromara.gis.service.http;

import cn.hutool.core.lang.Dict;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HTTP设备上传上下文归一化取值测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHttpDeviceUploadContextTest {

    private final LocalDateTime receivedAt = LocalDateTime.of(2026, 8, 26, 12, 0);

    @Test
    void readsFieldsCaseInsensitively() {
        Dict payload = Dict.create().set("FLOW", 1.23).set("PH", 7.2);
        GisHttpDeviceUploadContext context = context(payload);

        assertThat(context.valueAsText("flow")).isEqualTo("1.23");
        assertThat(context.valueAsText("FLOW")).isEqualTo("1.23");
        assertThat(context.valueAsText("pH")).isEqualTo("7.2");
    }

    @Test
    void readsNestedFieldsByDotPath() {
        Dict payload = Dict.create().set("DATA", Map.of("A", 12.3));
        GisHttpDeviceUploadContext context = context(payload);

        assertThat(context.valueAsText("DATA.A")).isEqualTo("12.3");
        assertThat(context.valueAsText("data.a")).isEqualTo("12.3");
    }

    @Test
    void buildsNormalizedIndexOnlyOnce() {
        Dict payload = Dict.create().set("FLOW", 1.23);
        GisHttpDeviceUploadContext context = context(payload);

        assertThat(context.valueAsText("flow")).isEqualTo("1.23");
        GisHttpPayloadIndex first = context.payloadIndex();
        GisHttpPayloadIndex second = context.payloadIndex();
        assertThat(second).isSameAs(first);
    }

    @Test
    void returnsNullForMissingOrNullPayload() {
        GisHttpDeviceUploadContext empty = context(Dict.create());
        assertThat(empty.valueAsText("NOPE")).isNull();
        assertThat(context(null).valueAsText("FLOW")).isNull();
        assertThat(context(Dict.create().set("FLOW", 1.23)).valueAsText(null)).isNull();
    }

    private GisHttpDeviceUploadContext context(Dict payload) {
        return new GisHttpDeviceUploadContext("{}", payload, receivedAt);
    }
}
