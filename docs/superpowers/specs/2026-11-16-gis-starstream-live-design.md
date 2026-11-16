# 星流直播对接设计（nanda-gis）

- 日期：2026-11-16
- 状态：待确认
- 关联：`/Users/ahao/workspace/project-workspace/starstream/docs/2026-09-20-openapi-reference.md`

## 1. 目标

提供一个供前端/第三方调用的内部接口：**传入监测设备主键，返回该设备下每路视频通道的直播地址**，地址自带拉流令牌，可直接交给播放器：

- `webrtc`：WHEP 端点（`/rtc/v1/whep/`）
- `wsflv`：WS-FLV 端点（`/api/v1/media/streams/.../wsflv.flv`）
- `httpflv`：HTTP-FLV 地址（`/<app>/<stream>.flv`）

每个地址都带 `?t=<拉流令牌>`，有效期以星流返回的 `expires_at` 为准。

## 2. 非目标

- 不做录像回放、云台控制、国标通道管理页面。
- 不改动现有 `gis_video_channel` CRUD 与静态 `streamUrl` 逻辑。
- 不改前端播放器；本次只交付后端接口。
- 不做通道数据本地同步/定时任务（后续有需要再加）。

## 3. 现状与关键约束（已核对星流代码与部署记录）

1. **通道表已存在**：`gis_video_channel` 已有 `device_id / channel_code / platform_type / stream_url`，前端也有维护页面。本次不新增表；通道数据直接取星流实时列表，避免两处维护。
2. **南大星流部署**：基址 `http://36.152.16.106:60011`（Web/API/WS/WHEP/HLS/FLV 同端口）。
3. **按播触发已是 token 模式**（2026-11-12 起 `STARSTREAM_GB_PLAY_TRIGGER_MODE=token`）：HTTP-FLV / WHEP 必须带 `?t=<拉流令牌>` 才会触发国标点播；**不带令牌不会点火**。
4. **WS-FLV 不能冷启动**：星流 `wsflv` 处理器先查“活跃会话”，流没起来直接返回 404 `stream not live`，且其上游 FLV 请求不转发令牌。因此要让三路地址同时可用，**后端必须在返回地址前先幂等调用一次 `POST /openapi/v1/gb/channels/{id}/play`**。
5. **响应信封**：星流 OpenAPI 的 HTTP 状态码恒为 200，成败看 `body.code`（0 成功）；错误体含 `data.request_id`。
6. **所需 scope**：`openapi.stream.play`（签拉流令牌）+ `openapi.gb.read`（列通道）+ `openapi.gb.play`（点火）。

## 4. 方案（已确认）

```
设备主键 deviceId
  → gis_monitor_device.device_code 作为 20 位国标设备ID
  → 列表接口：GET /openapi/v1/gb/channels?device_id=<deviceCode>&pageSize=100
  → 播放接口（指定 channelCode）：
       校验通道属于该设备（复用同一次通道列表查询）
       POST /openapi/v1/gb/channels/{channelId}/play      （幂等点火，best-effort）
       GET  /openapi/v1/gb/channels/{channelId}/playback  （starting 时短轮询到 playing）
       POST /openapi/v1/streams/play-token {app,name}     （签绑流令牌，带缓存）
       拼 webrtc / wsflv / httpflv 三个地址
```

- **通道来源**：星流实时列表（用户已选）。本地 `gis_video_channel` 不参与本次查询。
- **列表与播放分离**：列表接口只读通道、不点火不签令牌，可放心重复调用；播放接口才产生副作用（点火）与凭据（令牌）。
- **点火**：尽力而为。点火失败（scope 不足、enqueue failed、设备离线）只记日志并保留 `state`，**不阻断地址返回**——HTTP-FLV/WHEP 仍可自行触发。点火返回 `starting` 时最多等待 `warmup-wait-ms`（默认 8s）轮询到 `playing`，避免调用方首次拉流撞上冷启动；超时仍返回地址并带 `state=starting`。
- **令牌**：按 `(app, stream)` 缓存到过期前 5 分钟；星流侧 JWT 无状态，撤销 API Key 不影响已签令牌（这是星流既有边界）。
- **配置位置**：连接信息放 yml（与 GeoServer 一致），不新增配置表；API Key 走环境变量，避免入库/入仓。

## 5. 接口契约

两个接口分开：**先取通道列表，再按通道取播放地址**。列表不带令牌、不点火，
只有真正要播某一路时才点火并签发绑定该路的令牌。

### 5.1 `GET /gis/video-channel/device/{deviceId}/channels` — 设备通道列表

- 权限：`gis:videoChannel:query`
- 路径参数：`deviceId` — `gis_monitor_device.device_id`
- 只调星流 `GET /openapi/v1/gb/channels`，不点火、不签令牌。

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "deviceId": 123,
    "deviceCode": "34020000001110000001",
    "deviceName": "东门摄像机",
    "channels": [
      {
        "channelCode": "34020000001320000001",
        "channelName": "前门",
        "status": "ONLINE",
        "state": "idle",
        "viewers": 0
      }
    ]
  }
}
```

| 字段 | 说明 |
|---|---|
| `channelCode` | 国标通道 ID（20 位字符串），取播放地址时作为路径参数 |
| `channelName` | 通道名（星流返回） |
| `status` | 设备在线状态：`ONLINE` / `OFFLINE` |
| `state` | 星流列表的粗粒度播放态：`idle` / `playing` / `offline` / `unknown` |
| `viewers` | 当前使用方数量 |

### 5.2 `GET /gis/video-channel/device/{deviceId}/channels/{channelCode}/live` — 单通道播放地址

- 权限：`gis:videoChannel:query`
- 路径参数：`deviceId` — 设备主键；`channelCode` — 国标通道 ID
- 通道必须属于该设备：先按设备编号取通道列表再匹配，防止用 A 设备的设备主键 + B 设备的通道 ID 拼出越权地址；不匹配返回 `code=500`「该设备下不存在此视频通道」。

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "deviceId": 123,
    "deviceCode": "34020000001110000001",
    "deviceName": "东门摄像机",
    "channelCode": "34020000001320000001",
    "channelName": "前门",
    "app": "gb28181",
    "stream": "34020000001110000001_34020000001320000001",
    "state": "playing",
    "retryAfterMs": null,
    "error": null,
    "tokenExpiresAt": "2026-11-17T04:30:00Z",
    "urls": {
      "webrtc": "http://36.152.16.106:60011/rtc/v1/whep/?app=gb28181&stream=...&t=...",
      "wsflv": "ws://36.152.16.106:60011/api/v1/media/streams/gb28181/.../wsflv.flv?t=...",
      "httpflv": "http://36.152.16.106:60011/gb28181/....flv?t=..."
    }
  }
}
```

| 字段 | 说明 |
|---|---|
| `app` / `stream` | 固定 `gb28181` / `<设备ID>_<通道ID>` |
| `state` | 点火后的播放态：`starting` / `playing` / `failed` / `offline`；点火失败时为 `null` |
| `retryAfterMs` | `state=failed` 时的剩余冷却毫秒数 |
| `error` | 签令牌失败的原因；此时 `urls` 为 `null` |
| `tokenExpiresAt` | 拉流令牌过期时间（RFC3339 / UTC） |
| `urls.webrtc` | WHEP 端点，播放器需 POST SDP |
| `urls.wsflv` | WS-FLV，末段必须是 `.flv`（jessibuca 系播放器按尾缀判格式） |
| `urls.httpflv` | HTTP-FLV |

失败响应（沿用 RuoYi `R` 信封）：设备不存在/非视频设备/已禁用/设备编号为空、通道不属于该设备 → `code=500` + 中文原因；星流鉴权失败或超时 → `code=500` + 可读原因（含 `request_id`）。

## 6. 实现清单

| 文件 | 变更 |
|---|---|
| `config/StarStreamProperties.java` | 新增，`@ConfigurationProperties("gis.video.starstream")` |
| `client/StarStreamClient.java` | 新增，封装列通道 / 点火 / 查询播放态 / 签令牌，解析 `{code,msg,data}`，设置连接/读取超时 |
| `client/StarStreamPlayback.java` | 新增，单通道播放态（含 `retry_after_ms`） |
| `service/IGisVideoChannelService.java` | 新增 `queryDeviceLive(Long deviceId)` |
| `service/impl/GisVideoChannelServiceImpl.java` | 实现：设备校验 → 列通道 → 点火 → 签令牌 → 拼地址 |
| `domain/vo/GisVideoChannelListVo.java` | 新增，设备 + 通道列表（不含地址与令牌） |
| `domain/vo/GisVideoLiveVo.java` | 新增，单通道播放地址响应 |
| `controller/GisVideoChannelController.java` | 新增 `GET /device/{deviceId}/channels` 与 `GET /device/{deviceId}/channels/{channelCode}/live` |
| `application-dev.yml` / `application-prod.yml` | 新增 `gis.video.starstream` 配置块 |
| 测试 | `StarStreamClientTest`（MockRestServiceServer：URL/信封/错误）、`GisVideoLiveServiceTest`（设备校验/空通道/点火失败仍返回地址） |

配置样例：

```yaml
gis:
  video:
    starstream:
      enabled: true
      # 后端调用基址：容器内必须走内网，公网地址 NAT 回流不通
      base-url: http://192.168.77.42:60011
      # 返回给浏览器的播放地址基址（外网可达）；留空则沿用 base-url
      public-base-url: http://36.152.16.106:60011
      # 星流开放接口密钥，建议用环境变量注入
      api-key: ${STARSTREAM_OPENAPI_KEY:}
      app: gb28181
      warmup-enabled: true
      warmup-wait-ms: 8000
      connect-timeout-ms: 3000
      read-timeout-ms: 5000
      page-size: 100
```

## 7. 数据前提与边界

- **`gis_monitor_device.device_code` 必须是 20 位国标设备 ID**（用户已确认按此口径）。不符合时星流通道列表为空，接口返回空 `channels`，不会凭空猜 ID。
- 设备 `device_type` 含 `VIDEO` 才允许查询；禁用设备直接报错。
- 星流 API Key 有默认限流（60 rpm）。本接口一次调用约产生 `1 + 1 + N` 次星流请求，**只应在打开播放器时调用一次**，不要轮询。
- 令牌会出现在播放地址 query 中（星流媒体协议的要求），请按凭据管理日志与分享范围。
- 星流不可达时接口失败，不降级返回无令牌地址（无令牌地址在 token 模式下不会点火，返回它只会让调用方看到“连不上”）。

## 8. 验证

1. 单元测试 22 条：客户端 5 条（列通道、信封错误、签令牌、点火/播放态、通道 ID 编码），服务 17 条（列表不带令牌/不点火、通道归属校验、URL、ws/wss、令牌编码、缓存、冷启动等待、点火与签令牌失败处理、设备校验）。
2. `ruoyi-admin` 全量编译通过，定向测试 22/22 通过。
3. 真实联调（需用户提供 API Key）：对一台在线国标设备调用接口，确认三个地址可播、`state` 合理、令牌过期时间正确。

### 8.1 真实联调结果（2026-11-16，南大星流 `36.152.16.106:60011`）

- API Key 具备 `openapi.stream.play` / `openapi.gb.read` / `openapi.gb.play` 三个 scope。
- 星流现有 4 路国标通道：`点位1`~`点位4`，设备 ID `34020000001320000012`~`...15`，通道 ID `...0001`~`...0004`；每台设备一路通道。
- HTTP-FLV：`200`，首包 `FLV`。
- WS-FLV：`101 Switching Protocols`，二进制帧首包 `FLV`。
- WHEP：用 `H265/90000` 的 SDP 返回 `201`；用 `H264/90000` 返回 `400 5018`，因为该路摄像机实际编码是 **HEVC 2560x1440**。
- 星流 Java 客户端已用真实 Key 跑通：列通道 → 签令牌（297 字符）→ 点火 → 查播放态，全部成功。

**两个部署前提（重要）**

1. **WS-FLV 的 Origin 白名单**：实测带 `Origin: http://localhost:5174` 握手返回 `403`，不带 Origin 或带 `Origin: http://36.152.16.106:60011` 返回 `101`。浏览器从前端域名打开时必须让南大星流设置 `STARSTREAM_WS_ALLOWED_ORIGINS` 包含该前端 Origin（或 `*`），否则 wsflv 会被 403；令牌仍会逐次校验。
2. **HEVC 播放**：该路流是 HEVC，标准浏览器 WebRTC 对 HEVC 支持有限；前端优先用 `wsflv` / `httpflv` + 支持 HEVC 的播放器（如 jessibuca）。HTTP-FLV/WHEP 的 CORS 已由星流 nginx 配置为 `*`，跨域可直接用。

## 9. 评审修复记录（2026-11-16）

| 发现 | 处理 |
|---|---|
| 地址在流真正起来前返回，wsflv 冷启动 404 | 点火返回 `starting` 时按 `warmup-wait-ms`（默认 8s）轮询 playback 到 `playing`；超时保留 `starting` |
| 单路失败拖垮整个设备 | 每路单独签令牌，失败只写该路 `error`，其它路照常返回 |
| 每次请求重复签令牌，消耗星流配额 | 按 `(app, stream)` 缓存到过期前 5 分钟；离线通道跳过点火 |
| GET 响应可能被缓存 | 响应加 `Cache-Control: no-store` |
| 通道 ID 二次编码 | 改用 `pathSegment` + 单次 `build().encode()` |
| `+` 未转义导致令牌被服务端解成空格 | 令牌改用 `URLEncoder` 编码 |
| `retry_after_ms` 丢失 | 播放态与响应 VO 增加 `retryAfterMs` |

## 9.1 生产部署差异：内外网基址必须分开（2026-11-16）

生产实测：后端容器内访问 `http://36.152.16.106:60011` **Connection refused**（NAT 回流不通），
访问内网 `http://192.168.77.42:60011` 返回 200。但返回给浏览器的地址又必须是公网地址。

因此拆成两个字段：

| 字段 | 用途 | 生产值 |
|---|---|---|
| `base-url` | 后端调用星流 API（列通道/点火/签令牌） | `http://192.168.77.42:60011` |
| `public-base-url` | 拼返回给浏览器的三路地址 | `http://36.152.16.106:60011` |

`public-base-url` 留空时沿用 `base-url`，本地开发不受影响。

## 10. 视频设备在线状态（2026-11-16 追加）

视频设备没有采集数据，按「最新采集时间」判定必然离线。因此新增一条独立的判定路径：

| 项 | 内容 |
|---|---|
| 判定口径 | 星流返回该设备通道列表**非空**，且其中**至少一路** `status=ONLINE` → 设备在线；否则离线 |
| 扫描周期 | 10 分钟（`gis.video-device-status-scheduler.fixed-delay`，默认 600000ms，首次延迟 60s） |
| 状态写入 | 复用 `health_status`，状态变化时写 `gis_device_status_log`（原因：系统定时按星流通道刷新视频设备状态），并触发既有在线/离线预警评估 |
| 星流不可达 | **保持原状态**，不因一次网络抖动把整批摄像机刷成离线 |
| 设备编号为空 | 查不到星流通道，直接判离线 |
| 范围 | 只处理启用（`status='0'`）且 `device_type` 含 `VIDEO` 的设备 |

**两条路径互不覆盖**：`selectAllForHealthStatusRefresh()`（按采集时间）现在排除视频设备，
排除条件带 `device_type is null` 分支，否则 `find_in_set` 对 NULL 返回 NULL 会把类型为空的设备一起漏掉。

**手动刷新也走同一口径**：`GisDeviceStatusController` 的 `POST /{deviceId}/refresh` 对视频设备
改为调用 `IGisVideoDeviceStatusService#refreshOnlineStatus(device)`，避免用户在页面上点「刷新」
把摄像机刷成离线。

**新增文件**：`IGisVideoDeviceStatusService` / `GisVideoDeviceStatusServiceImpl` /
`GisVideoDeviceStatusScheduler`；`GisDeviceTypeEnum.containsVideo` 作为共享判定。
