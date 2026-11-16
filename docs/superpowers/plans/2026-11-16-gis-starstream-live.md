# 星流直播对接实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `GET /gis/video-channel/device/{deviceId}/live`，按设备返回星流 `webrtc` / `wsflv` / `httpflv` 三路带令牌直播地址。

**Architecture:** 设备主键 → `gis_monitor_device.device_code`（国标设备ID）→ 星流 `GET /openapi/v1/gb/channels` 取通道 → 每路先幂等点火、再签拉流令牌 → 拼三路地址。星流调用集中在 `StarStreamClient`，业务编排在独立的 `GisVideoLiveServiceImpl`，不改动既有视频通道 CRUD 与其测试。

**Tech Stack:** Java 21、Spring Boot、RestTemplate、Jackson 2、JUnit 5 + AssertJ + Mockito。

**Spec:** `docs/superpowers/specs/2026-11-16-gis-starstream-live-design.md`

## Global Constraints

- 星流 OpenAPI 的 HTTP 状态码恒为 200，成败只看响应体 `code`（0 成功）；错误体 `data.request_id` 必须带进异常信息。
- 返回地址必须带 `?t=<拉流令牌>`；无令牌地址在 token 触发模式下不会点火。
- wsflv 地址末段必须是 `wsflv.flv`（播放器按尾缀判格式）。
- 星流 API Key 只从配置/环境变量读取，不写死、不入库。
- 设备 `device_type` 为逗号分隔，含 `VIDEO` 才允许查询。
- 不修改 `GisVideoChannelServiceImpl` 的构造函数（既有测试直接 `new` 它）。

## Review Focus

- 星流返回 `rows: []` 时接口返回空数组而不是报错——设备可能只是没挂通道。
- 点火失败（权限、超时、设备离线）不能让整个接口失败——地址仍应返回，`state` 为空。
- `base-url` 以 `/` 结尾、或为 `https` 时必须正确拼出 FLV/WHEP 与 `wss://`。
- `device_code` 不是 20 位国标 ID 时，星流列表为空——不能猜 ID、不能返回别的设备的通道。
- 令牌含 `+` `/` `=` 等字符时必须按 query 参数编码，不能直接字符串拼接。

---

### Task 1: 星流配置与客户端

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/StarStreamProperties.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/client/StarStreamException.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/client/StarStreamGbChannel.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/client/StarStreamPlayToken.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/client/StarStreamPlayState.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/client/StarStreamClient.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/client/StarStreamClientTest.java`

**Interfaces:**
- Produces:
  - `StarStreamProperties`: getters `getEnabled()`, `getBaseUrl()`, `getApiKey()`, `getApp()`, `getWarmupEnabled()`, `getConnectTimeoutMs()`, `getReadTimeoutMs()`, `getPageSize()`.
  - `StarStreamClient.listGbChannels(String gbDeviceId): List<StarStreamGbChannel>`
  - `StarStreamClient.issuePlayToken(String app, String name): StarStreamPlayToken`
  - `StarStreamClient.playChannel(String channelId): StarStreamPlayState`
  - `StarStreamGbChannel(String id, String deviceId, String name, String status, String state, int viewers)`
  - `StarStreamPlayToken(String token, String app, String name, String expiresAt)`
  - `StarStreamPlayState(String channelId, String deviceId, String state)`
  - `StarStreamException(int code, String message, String requestId)`，getter `getCode()` / `getRequestId()`

- [ ] **Step 1: 写失败测试 `StarStreamClientTest`**

覆盖四条：列通道解析、信封错误、签令牌请求体、点火返回 state。

```java
@BeforeEach
void setUp() {
    StarStreamProperties properties = new StarStreamProperties();
    properties.setBaseUrl("http://starstream:60011");
    properties.setApiKey("ssk_test_key");
    properties.setPageSize(100);
    restTemplate = new RestTemplate();
    server = MockRestServiceServer.createServer(restTemplate);
    client = new StarStreamClient(properties, restTemplate);
}

@Test
void listGbChannelsParsesRows() {
    server.expect(requestTo("http://starstream:60011/openapi/v1/gb/channels?device_id=34020000001110000001&pageSize=100&pageNum=1"))
        .andRespond(withSuccess("""
            {"code":0,"msg":"ok","data":{"rows":[{"id":"34020000001320000001","device_id":"34020000001110000001","name":"前门","status":"ONLINE","state":"idle","viewers":0}],"total":1,"pageSize":100,"pageNum":1}}
            """, MediaType.APPLICATION_JSON));
    List<StarStreamGbChannel> rows = client.listGbChannels("34020000001110000001");
    assertThat(rows).hasSize(1);
    assertThat(rows.get(0).id()).isEqualTo("34020000001320000001");
    assertThat(rows.get(0).name()).isEqualTo("前门");
}

@Test
void envelopeErrorCarriesRequestId() {
    server.expect(anything()).andRespond(withSuccess(
        "{\"code\":401,\"msg\":\"invalid api key\",\"data\":{\"request_id\":\"rid-1\"}}",
        MediaType.APPLICATION_JSON));
    assertThatThrownBy(() -> client.listGbChannels("34020000001110000001"))
        .isInstanceOf(StarStreamException.class)
        .hasMessageContaining("invalid api key")
        .satisfies(e -> {
            assertThat(((StarStreamException) e).getCode()).isEqualTo(401);
            assertThat(((StarStreamException) e).getRequestId()).isEqualTo("rid-1");
        });
}

@Test
void issuePlayTokenPostsAppAndName() {
    server.expect(requestTo("http://starstream:60011/openapi/v1/streams/play-token"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().json("{\"app\":\"gb28181\",\"name\":\"D_C\"}", true))
        .andRespond(withSuccess("""
            {"code":0,"msg":"ok","data":{"token":"jwt","app":"gb28181","name":"D_C","expires_at":"2026-11-17T04:30:00Z"}}
            """, MediaType.APPLICATION_JSON));
    StarStreamPlayToken token = client.issuePlayToken("gb28181", "D_C");
    assertThat(token.token()).isEqualTo("jwt");
    assertThat(token.expiresAt()).isEqualTo("2026-11-17T04:30:00Z");
}

@Test
void playChannelReturnsState() {
    server.expect(requestTo("http://starstream:60011/openapi/v1/gb/channels/C1/play"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess("""
            {"code":0,"msg":"ok","data":{"channel_id":"C1","device_id":"D1","state":"starting"}}
            """, MediaType.APPLICATION_JSON));
    assertThat(client.playChannel("C1").state()).isEqualTo("starting");
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -Dtest=StarStreamClientTest -DfailIfNoTests=false test`
Expected: 编译失败，`StarStreamClient` 等类不存在。

- [ ] **Step 3: 实现类**

`StarStreamProperties` 用 `@Data @Component @ConfigurationProperties(prefix = "gis.video.starstream")`，字段与默认值见设计文档。

`StarStreamClient`：
- `@Component`，public 构造 `StarStreamClient(StarStreamProperties)` 用 `SimpleClientHttpRequestFactory` 设置 connect/read 超时（`Duration.ofMillis`）并 `@Autowired`；包级构造 `StarStreamClient(StarStreamProperties, RestTemplate)` 供测试。
- 每个请求带 `Authorization: Bearer <apiKey>`。
- 用 `com.fasterxml.jackson.databind.ObjectMapper` 解析 `{code,msg,data}`；`code != 0` 抛 `StarStreamException`。
- `listGbChannels` 循环分页直到取满 `total`（最多 20 页）。
- 4xx/5xx 与 `ResourceAccessException` 统一包成 `StarStreamException(502, ...)`。

- [ ] **Step 4: 运行测试确认通过**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -Dtest=StarStreamClientTest -DfailIfNoTests=false test`
Expected: 4 tests PASS。

---

### Task 2: 直播地址服务与接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisVideoLiveVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisVideoLiveService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisVideoLiveServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisVideoChannelController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisVideoLiveServiceImplTest.java`

**Interfaces:**
- Consumes: Task 1 的 `StarStreamClient`、`StarStreamProperties`、三个 record、`StarStreamException`。
- Produces: `IGisVideoLiveService.queryDeviceLive(Long deviceId): GisVideoLiveVo`；VO 字段见设计文档。

- [ ] **Step 1: 写失败测试 `GisVideoLiveServiceImplTest`**

```java
private GisMonitorDeviceMapper deviceMapper;
private StarStreamClient client;
private StarStreamProperties properties;
private GisVideoLiveServiceImpl service;

@BeforeEach
void setUp() {
    deviceMapper = mock(GisMonitorDeviceMapper.class);
    client = mock(StarStreamClient.class);
    properties = new StarStreamProperties();
    properties.setEnabled(true);
    properties.setBaseUrl("http://36.152.16.106:60011");
    properties.setApp("gb28181");
    properties.setWarmupEnabled(true);
    service = new GisVideoLiveServiceImpl(deviceMapper, client, properties);
}

@Test
void buildsThreeUrlsWithToken() {
    GisMonitorDevice device = videoDevice("D1", "34020000001110000001");
    when(deviceMapper.selectById(1L)).thenReturn(device);
    when(client.listGbChannels("34020000001110000001"))
        .thenReturn(List.of(new StarStreamGbChannel("C1", "34020000001110000001", "前门", "ONLINE", "idle", 0)));
    when(client.playChannel("C1")).thenReturn(new StarStreamPlayState("C1", "34020000001110000001", "starting"));
    when(client.issuePlayToken("gb28181", "D_C"))
        .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", "D_C", "2026-11-17T04:30:00Z"));

    GisVideoLiveVo vo = service.queryDeviceLive(1L);

    assertThat(vo.getChannels()).hasSize(1);
    GisVideoLiveVo.ChannelLiveVo ch = vo.getChannels().get(0);
    assertThat(ch.getState()).isEqualTo("starting");
    assertThat(ch.getUrls().getWebrtc())
        .isEqualTo("http://36.152.16.106:60011/rtc/v1/whep/?app=gb28181&stream=34020000001110000001_C1&t=jwt-token");
    assertThat(ch.getUrls().getWsflv())
        .isEqualTo("ws://36.152.16.106:60011/api/v1/media/streams/gb28181/34020000001110000001_C1/wsflv.flv?t=jwt-token");
    assertThat(ch.getUrls().getHttpflv())
        .isEqualTo("http://36.152.16.106:60011/gb28181/34020000001110000001_C1.flv?t=jwt-token");
}

@Test
void httpsBaseUsesWss() { /* baseUrl=https://host:60011，断言 wsflv 以 wss://host:60011/ 开头 */ }

@Test
void emptyChannelsReturnsEmptyList() { /* client 返回空 list，断言 channels 为空且不抛异常 */ }

@Test
void warmupFailureStillReturnsUrls() {
    // playChannel 抛 StarStreamException(500,"enqueue failed","rid")
    // 断言 urls 三键非空、state 为 null
}

@Test
void rejectsNonVideoDevice() {
    GisMonitorDevice device = videoDevice("D1", "34020000001110000001");
    device.setDeviceType("FLOW");
    when(deviceMapper.selectById(1L)).thenReturn(device);
    assertThatThrownBy(() -> service.queryDeviceLive(1L))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("不是视频设备");
}

@Test
void rejectsBlankDeviceCode() {
    GisMonitorDevice device = videoDevice("D1", " ");
    when(deviceMapper.selectById(1L)).thenReturn(device);
    assertThatThrownBy(() -> service.queryDeviceLive(1L))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("设备编号未配置");
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -Dtest=GisVideoLiveServiceImplTest -DfailIfNoTests=false test`
Expected: 编译失败，`GisVideoLiveServiceImpl` 不存在。

- [ ] **Step 3: 实现 VO、Service、Controller**

`GisVideoLiveVo`：`deviceId / deviceCode / deviceName / channels`；嵌套 `ChannelLiveVo`（`channelCode / channelName / app / stream / state / tokenExpiresAt / urls`）与 `PlayUrlsVo`（`webrtc / wsflv / httpflv`）。

`GisVideoLiveServiceImpl.queryDeviceLive`：
1. `deviceMapper.selectById(deviceId)`，为空抛 `ServiceException("监测设备不存在")`。
2. `deviceType` 按逗号拆分含 `VIDEO`，否则抛 `ServiceException("该设备不是视频设备")`。
3. `status != "0"` 抛 `ServiceException("视频设备已禁用")`。
4. `deviceCode` 空白抛 `ServiceException("设备编号未配置，无法定位星流设备")`。
5. `!enabled` 或 baseUrl/apiKey 空白抛 `ServiceException("星流视频服务未配置")`。
6. `client.listGbChannels(deviceCode)`，空则返回空 `channels`。
7. 每路：先 `playChannel(channelCode)`（try/catch，失败只 warn、state=null），再 `issuePlayToken(app, stream)`，再拼地址。
8. `StarStreamException` 统一转 `ServiceException("星流接口调用失败：" + msg + "（request_id=" + id + "）")`。

URL 拼接（base 去尾斜杠）：
- `flv = base + "/" + app + "/" + stream + ".flv?t=" + encode(token)`
- `wsflv = wsBase + "/api/v1/media/streams/" + app + "/" + stream + "/wsflv.flv?t=" + encode(token)`
- `whep = base + "/rtc/v1/whep/?app=" + encode(app) + "&stream=" + encode(stream) + "&t=" + encode(token)`
- `wsBase`：`https` → `wss`，`http` → `ws`，其余原样。

Controller 增加字段 `private final IGisVideoLiveService videoLiveService;` 与：

```java
@SaCheckPermission("gis:videoChannel:query")
@GetMapping("/device/{deviceId}/live")
public R<GisVideoLiveVo> deviceLive(@NotNull(message = "设备主键不能为空") @PathVariable Long deviceId) {
    return R.ok(videoLiveService.queryDeviceLive(deviceId));
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -Dtest=GisVideoLiveServiceImplTest -DfailIfNoTests=false test`
Expected: 全部 PASS。

---

### Task 3: 配置与整体验证

**Files:**
- Modify: `ruoyi-admin/src/main/resources/application-dev.yml`（`gis:` 下新增 `video.starstream`）
- Modify: `ruoyi-admin/src/main/resources/application-prod.yml`
- Modify (if needed): `docs/superpowers/specs/2026-11-16-gis-starstream-live-design.md` 的实施记录

- [ ] **Step 1: 加配置**

```yaml
  video:
    starstream:
      enabled: true
      base-url: http://36.152.16.106:60011
      api-key: ${STARSTREAM_OPENAPI_KEY:}
      app: gb28181
      warmup-enabled: true
      connect-timeout-ms: 3000
      read-timeout-ms: 5000
      page-size: 100
```

- [ ] **Step 2: 编译全模块**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`
Expected: BUILD SUCCESS。

- [ ] **Step 3: 跑定向测试**

Run: `./mvnw -q -pl ruoyi-modules/ruoyi-gis -Dtest=StarStreamClientTest,GisVideoLiveServiceImplTest -DfailIfNoTests=false test`
Expected: 全部 PASS。

- [ ] **Step 4: 真实联调（需要用户提供 API Key）**

```bash
export STARSTREAM_OPENAPI_KEY='<key>'
# 启动后端后：
curl -H 'clientid: e5cd7e4891bf95d1d19206ce24a7b32e' \
  -H 'Authorization: Bearer <登录令牌>' \
  'http://127.0.0.1:8080/gis/video-channel/device/<deviceId>/live'
```

Expected: `channels` 非空，三路地址齐全；用 `curl -I` 或播放器验证 `httpflv` 可出流。

## 未做（本计划外）

- 录像、云台、HLS、通道本地覆盖、前端播放器。
- 未执行 git commit：用户未要求提交。

## 执行记录（2026-11-16）

- Task 1–3 已实现：新增 7 个主类、1 个播放态 record、2 个测试类；`ruoyi-admin` 全量编译通过。
- 定向测试：`StarStreamClientTest` 5 条 + `GisVideoLiveServiceImplTest` 14 条，19/19 通过；既有 `GisCrudUpdateStatusTest` 6 条、`GisVideoControlServiceImplTest` 3 条保持通过。
- 评审后追加（已写回设计文档 §9）：冷启动等待 `warmup-wait-ms`（整次请求共享预算）、单路失败隔离、令牌缓存、`Cache-Control: no-store`、通道 ID 单次编码、令牌 `+` 转义、`retry_after_ms` 透出。
- 真实联调已完成（2026-11-16）：HTTP-FLV `200` 首包 `FLV`、WS-FLV `101` 二进制帧 `FLV`、WHEP 用 `H265` SDP 返回 `201`；Java 客户端用真实 Key 跑通列通道/签令牌/点火/查播放态。细节见设计文档 §8.1。
- 部署前提：wsflv 浏览器握手需要南大星流把前端 Origin 加入 `STARSTREAM_WS_ALLOWED_ORIGINS`（当前仅同源）；该路摄像机是 HEVC，前端优先用 wsflv/httpflv + HEVC 播放器。
- 未执行 git commit：用户未要求提交。
