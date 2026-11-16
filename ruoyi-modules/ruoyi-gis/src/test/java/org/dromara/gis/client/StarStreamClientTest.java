package org.dromara.gis.client;

import org.dromara.gis.config.StarStreamProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * 星流开放接口客户端测试。
 *
 * @author Liu Hao
 */
class StarStreamClientTest {

    private MockRestServiceServer server;
    private StarStreamClient client;

    @BeforeEach
    void setUp() {
        StarStreamProperties properties = new StarStreamProperties();
        properties.setBaseUrl("http://starstream:60011");
        properties.setApiKey("ssk_test_key");
        properties.setPageSize(100);
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.createServer(restTemplate);
        client = new StarStreamClient(properties, restTemplate);
    }

    @Test
    void listGbChannelsParsesRows() {
        server.expect(once(), requestTo("http://starstream:60011/openapi/v1/gb/channels"
                + "?device_id=34020000001110000001&pageSize=100&pageNum=1"))
            .andRespond(withSuccess("""
                {"code":0,"msg":"ok","data":{"rows":[{"id":"34020000001320000001","device_id":"34020000001110000001","name":"前门","status":"ONLINE","state":"idle","viewers":0}],"total":1,"pageSize":100,"pageNum":1}}
                """, MediaType.APPLICATION_JSON));

        List<StarStreamGbChannel> rows = client.listGbChannels("34020000001110000001");

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).id()).isEqualTo("34020000001320000001");
        assertThat(rows.get(0).deviceId()).isEqualTo("34020000001110000001");
        assertThat(rows.get(0).name()).isEqualTo("前门");
        assertThat(rows.get(0).status()).isEqualTo("ONLINE");
        assertThat(rows.get(0).state()).isEqualTo("idle");
        server.verify();
    }

    @Test
    void envelopeErrorCarriesRequestId() {
        server.expect(anything()).andRespond(withSuccess(
            "{\"code\":401,\"msg\":\"invalid api key\",\"data\":{\"request_id\":\"rid-1\"}}",
            MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.listGbChannels("34020000001110000001"))
            .isInstanceOf(StarStreamException.class)
            .hasMessageContaining("invalid api key")
            .satisfies(error -> {
                StarStreamException e = (StarStreamException) error;
                assertThat(e.getCode()).isEqualTo(401);
                assertThat(e.getRequestId()).isEqualTo("rid-1");
            });
    }

    @Test
    void issuePlayTokenPostsAppAndName() {
        server.expect(once(), requestTo("http://starstream:60011/openapi/v1/streams/play-token"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("{\"app\":\"gb28181\",\"name\":\"D_C\"}", true))
            .andRespond(withSuccess("""
                {"code":0,"msg":"ok","data":{"token":"jwt","app":"gb28181","name":"D_C","expires_at":"2026-11-17T04:30:00Z"}}
                """, MediaType.APPLICATION_JSON));

        StarStreamPlayToken token = client.issuePlayToken("gb28181", "D_C");

        assertThat(token.token()).isEqualTo("jwt");
        assertThat(token.app()).isEqualTo("gb28181");
        assertThat(token.name()).isEqualTo("D_C");
        assertThat(token.expiresAt()).isEqualTo("2026-11-17T04:30:00Z");
        server.verify();
    }

    @Test
    void playChannelReturnsState() {
        server.expect(once(), requestTo("http://starstream:60011/openapi/v1/gb/channels/C1/play"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("""
                {"code":0,"msg":"ok","data":{"channel_id":"C1","device_id":"D1","state":"starting"}}
                """, MediaType.APPLICATION_JSON));

        StarStreamPlayState state = client.playChannel("C1");

        assertThat(state.channelId()).isEqualTo("C1");
        assertThat(state.deviceId()).isEqualTo("D1");
        assertThat(state.state()).isEqualTo("starting");
        server.verify();
    }

    @Test
    void playsAndReadsPlaybackWithEncodedIdOnce() {
        server.expect(once(), requestTo("http://starstream:60011/openapi/v1/gb/channels/a%20b/play"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("""
                {"code":0,"msg":"ok","data":{"channel_id":"a b","device_id":"D1","state":"failed","retry_after_ms":8000}}
                """, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("http://starstream:60011/openapi/v1/gb/channels/a%20b/playback"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""
                {"code":0,"msg":"ok","data":{"channel_id":"a b","device_id":"D1","state":"playing","hls_ready":true}}
                """, MediaType.APPLICATION_JSON));

        StarStreamPlayState state = client.playChannel("a b");
        StarStreamPlayback playback = client.getChannelPlayback("a b");

        assertThat(state.state()).isEqualTo("failed");
        assertThat(state.retryAfterMs()).isEqualTo(8000L);
        assertThat(playback.state()).isEqualTo("playing");
        assertThat(playback.retryAfterMs()).isNull();
        server.verify();
    }
}
