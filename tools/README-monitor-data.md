# 污染源在线监测数据抓取

对接「全椒县污染源在线监测平台」（`http://112.26.9.236:32000`，IIS + ASP.NET WebForms）的
**监控数据实时监测**页面，输出结构化监测数据。

## 两套实现的分工（先看这里）

同一份平台数据现在有 **两套** 实现，定位不同，不要混用：

| 实现 | 位置 | 定位 |
|---|---|---|
| **Java 生产链路** | `ruoyi-gis` 的 `org.dromara.gis.pull.pmc` + `GisDevicePullExecutor` + `GisDevicePullScheduler` | **正式采集链路**：按 1 分钟周期拉取污水实时数据，逐指标写入 `gis_monitor_data_latest` 与 TDengine 历史表，落到水质监测专题页展示 |
| **Python 对照工具** | `tools/monitor_data_crawler.py`（查询/导出）、`tools/monitor_collector.py`（轮询落盘） | **对照验证与临时取数**：不写业务库，只输出 JSONL/SQLite/CSV；用于交叉验证 Java 侧入库值、临时导出、问题排查 |

Java 侧是本期新增的能力，**生产上以 Java 为准**；Python 侧保留下来做回归对照
（同一时刻两边各拉一次，逐站点比对指标值、采样时间与设备映射是否一致）。

本文余下内容都是 Python 侧工具的使用说明。

## Python 工具

两个脚本，分工明确：

| 脚本 | 用途 |
|---|---|
| `tools/monitor_data_crawler.py` | 一次性查询/导出：指定类型、时间粒度、企业，输出 table/json/csv |
| `tools/monitor_collector.py` | 持续采集：轮询实时数据、去重、落 JSONL/SQLite，供长期监测用 |

`monitor_collector.py` 依赖 `monitor_data_crawler.py` 的登录与解析逻辑。

## 为什么不需要浏览器

登录页的验证码是**纯前端生成**的：页面 `onload` 时由 JS 随机生成 4 位字母写入只读框
`checkCode`，用户照抄到 `input1`。服务端只校验两者是否一致，不校验来源。
密码提交前由 `FuncVerifyPwd()` 做 Base64 编码。

因此只需 `requests` 维持会话即可完成登录，无需 Playwright/Chromium：

1. `GET /Login.aspx` → 取 `__VIEWSTATE` / `__EVENTVALIDATION`
2. `POST /Login.aspx`（`txtUser`、`txtPassword`=base64、`input1`=`checkCode`）→ 302 + `.ASPXAUTH`
3. `GET /Default.aspx?SysCode=001` → 建立业务系统会话上下文
4. `GET/POST /PMC/Report/pmc/PMCDefault.aspx` → 数据表

## 安装依赖

```bash
python3 -m venv .venv && .venv/bin/pip install requests beautifulsoup4 lxml
```

## 运行

```bash
# 默认：污水 + 小时数据，打印表格
python3 tools/monitor_data_crawler.py

# 指定类型与时间粒度
python3 tools/monitor_data_crawler.py --tab 废气 --period 分钟数据

# 按企业名称筛选
python3 tools/monitor_data_crawler.py --corp 全柴 --period 实时数据

# 导出 JSON / CSV
python3 tools/monitor_data_crawler.py --all --format json --output tools/out/monitor_all.json

# 导出 Excel 可直接打开的 CSV
python3 tools/monitor_data_crawler.py --tab 污水 --period 小时数据 --format csv --output monitor.csv
```

### 参数

| 参数 | 说明 | 默认 |
|---|---|---|
| `--tab` | 类型：`污水` / `废气` | `污水` |
| `--period` | 时间类型：`实时数据` / `分钟数据` / `小时数据` / `日数据` | `小时数据` |
| `--all` | 抓取全部 8 种组合（忽略 `--tab`/`--period`） | 关闭 |
| `--corp` | 企业名称模糊匹配 | 空 |
| `--format` | `table` / `json` / `csv` | `table` |
| `--output` | 输出文件；缺省打印到标准输出 | 空 |
| `--base-url` / `--syscode` | 站点根地址 / 业务系统编号 | `http://112.26.9.236:32000` / `001` |
| `--username` / `--password` | 登录凭据 | `jkq` / `qjjkq@2020` |
| `--strict` | 任一组合失败即整体失败（非零退出码） | 关闭 |

## 输出字段

字段名直接取自页面表头，**随类型变化**，因此是动态列：

- 污水：污染企业、排放口、采样时间、污水流量、COD、氨氮、TOC、PH值、总磷
  （实时数据下流量单位为 `l/s`，其余粒度为 `t`）
- 废气：污染企业、排放口、采样时间、废气流量、SO2、烟尘、氮氧化物、CO

每行额外带 `corp_code`（页面下钻链接里的企业编码，可用于关联明细页）
和 `detail_url`（`/PMC/MonitorData/MonitorData.aspx?pollution_code=...`）。
页面无数据的单元格记作 `/`。

## 已知限制

**「废气 + 实时数据」组合在服务端就是坏的。** 该组合请求约 30 秒后返回
「您访问的页面不能正常显示，请联系系统管理员。」脚本会识别这个错误页并直接报
`SiteError`，不做无效重试（其余 7 种组合均正常）。

如果之后需要这个组合，得找平台运维确认后端；脚本侧无需改动。

## 相关页面

| 页面 | 路径 | 用途 |
|---|---|---|
| 监控数据实时监测 | `/PMC/Report/pmc/PMCDefault.aspx` | 本脚本对接的全量数据列表 |
| 监测数据实时记录 | `/PMC/Query/RTDataQueryN.aspx?ShowTree=1` | 另一入口，带左侧树 |
| 企业明细 | `/PMC/MonitorData/MonitorData.aspx?pollution_code=<编码>` | 单企业曲线/历史区间查询 |
| 污染物报表 | `PMC/Report/DataReport/CorpEmitionReportN.aspx` | 排量报表 |
| 污染物浓度报表 | `PMC/Report/DataReport/CorpChromaReportN.aspx` | 浓度报表 |

## 测试

解析与采集逻辑用离线 fixture / 替身客户端覆盖，不依赖实网（数据每天在变、平台可能挂）：

```bash
python3 -m pytest tools/tests/ -q          # 全部
python3 -m pytest tools/tests/test_monitor_collector.py -q   # 仅采集器
```

覆盖：嵌套表导致的表头污染、表头被误当数据行、逐列值映射、企业编码取自 `href`、
URL 编码、废气/污水列名差异、`&nbsp;` 归一化、服务端错误页与会话失效的识别；
以及采集器侧的去重键、JSONL 与 SQLite 两种后端口径一致、空采样时间跳过、
时钟校准后的延迟指标不为负。

> 其中「会话失效」一项是修出来的真 bug：未登录响应整页只有一个 `<script>`，
> 而 `BeautifulSoup.get_text()` **不返回 script 内容**（lxml / html.parser 都是空串），
> 只用 `get_text()` 检查会静默失效。现改为同时检查 `soup.get_text() + str(soup)`。
>
> 另一个是模块导入方式导致的：采集器早期用 `sys.path` hack 导入爬取模块，
> 使 `monitor_data_crawler` 被加载成两个互不相干的模块实例，
> 跨模块的 `except MonitorError` 因此永远匹配不上。已改为包内相对导入。

## 采集污水实时数据

脚本：`tools/monitor_collector.py`

「实时数据」视图每行是**该站点最新的一条读数**，不是历史快照——所以平台不给历史，
要积累只能按固定间隔轮询。采集器负责轮询 + 去重 + 落盘。

```bash
# 采集一次（默认落到 tools/out/wastewater_realtime.db）
python3 tools/monitor_collector.py --once

# 每 60 秒采集一次，持续运行（Ctrl-C 优雅退出）
python3 tools/monitor_collector.py --watch --interval 60

# 换成 JSONL（便于 tail / 流式给下游消费）
python3 tools/monitor_collector.py --watch --interval 60 --store tools/out/ww.jsonl
```

输出一行状态：

```
抓取 49 条 | 新增 6 | 重复 43 | 累计 56 | 最新采样 2026-09-15 10:55:00（延迟 187s）| .../ww.db
```

### 去重口径

去重键是 **`(企业编码, 排放口, 采样时间)`**。同一个站点在同一采样时刻只会写入一条，
因此重复轮询不会产生重复行，可以放心地高频跑。注意同一家企业可能有多个排放口
（如"污水总排口"与"污水进口"），它们是不同的监测点。

### 存储后端怎么选

按文件扩展名自动选择：

| 扩展名 | 行为 | 适用 |
|---|---|---|
| `.db` / `.sqlite` | 主键去重，O(log n) 插入，带时间索引 | **默认，`--watch` 长跑必选** |
| `.jsonl` / `.ndjson` | 按行追加，每次写入前把已有键读进内存 | 便于 `tail`、diff、流式消费；**跑几天后启动会明显变慢**，仅适合短周期 |

JSONL 的去重是「读全文件 → 建键集合」，条数上万后会成为瓶颈，
所以默认给的是 SQLite。两种后端在主键计数口径上一致（有测试保证）。

小技巧：SQLite 虽然不能直接看，但一条命令就能导出成 JSONL：

```bash
sqlite3 -json tools/out/wastewater_realtime.db \
  "SELECT * FROM wastewater_reading ORDER BY sampled_at" > export.json
```

### 时钟校准

平台服务器时钟比本机**快约 2 分钟**（实测）。直接拿本机时间算延迟会得到负数，
所以采集器改用 HTTP 响应头 `Date` 作为参考时刻，并对残留的秒级抖动做归零处理。

实测实时数据本身有 **约 2–3 分钟延迟**——即"最新采样时间"比平台服务器当前时间早 2–3 分钟，
这是站点上报链路固有的，不是采集问题。

### 轮询间隔怎么选

各站点按分钟错峰上报，观测到 49 个站点分散在相邻 1–2 分钟内。

| 间隔 | 请求量/天 | 数据完整度 |
|---|---|---|
| 60s | ~1440 | 基本完整捕获每分钟读数 |
| 5min | ~288 | 每个站点每 5 分钟留 1 条，丢失中间读数 |
| 10min | ~144 | 只能看趋势 |

如果要的是**完整分钟级序列**，用 60s；如果只做趋势/达标判断，
用平台自带的「分钟数据」「小时数据」聚合视图反而更省事（见下节）。

### 历史数据回补

比轮询更高效的路子是**企业明细页**，它支持时间区间查询：

```
/PMC/MonitorData/MonitorData.aspx?pollution_code=<企业编码>
```

表单字段：`DpSite`(排放口) / `ddlType`(0=排放浓度, 1=排放量) /
`ddlTimeType`(RT/Minute/Hour/Day) / `txtKS`(起) / `txtJS`(止) / `btSubmit`(搜索)。

实测按 08:00–10:50 查询单个企业的分钟数据，返回 3 张表（流量、COD、氨氮），
各 161 行。**一次请求拿到一家企业一个排口的全部参数**，
所以 49 家企业约 50 次请求即可回补一整天分钟数据——比轮询高效得多。

注意：该页面的图表走 .NET Chart 控件（数据嵌在 ViewState 里），
但**数据表是普通 HTML**，可直接解析（同 `pmc` 页面的 `_find_data_table` 思路）。

## 定时运行

### 每分钟级采集：用系统调度，不要用对话式定时任务

采集器自身就带 `--watch`，**长期跑直接让它常驻最省事**：

```bash
nohup python3 tools/monitor_collector.py \
  --watch --interval 60 --store tools/out/wastewater_realtime.db \
  >> tools/out/collector.log 2>&1 &
```

或用 cron 每分钟唤醒一次（`--once`，靠去重保证不重复写）：

```cron
* * * * * cd /path/to/nanda-gis && /path/to/python tools/monitor_collector.py \
  --once --store tools/out/wastewater_realtime.db --quiet >> tools/out/collector.log 2>&1
```

> 对话式定时任务的最小周期是 **1 小时**，做不到"实时"。所以分钟级采集必须走
> `--watch` 常驻或系统 cron / launchd。对话式任务适合放**每小时/每天的汇总**。

macOS 上更稳的是 launchd（崩溃自动拉起、开机自启）：

```xml
<!-- ~/Library/LaunchAgents/com.nanda.monitor.plist -->
<key>ProgramArguments</key>
<array>
  <string>/Users/ahao/.workbuddy/binaries/python/envs/default/bin/python</string>
  <string>/Users/ahao/workspace/muniu-workspace/project/nanda-gis/tools/monitor_collector.py</string>
  <string>--watch</string><string>--interval</string><string>60</string>
</array>
<key>KeepAlive</key><true/>
<key>RunAtLoad</key><true/>
```

加载：`launchctl load ~/Library/LaunchAgents/com.nanda.monitor.plist`

### 粗粒度快照

只要趋势、不要分钟级序列时，用 cron 每小时落一份全量快照即可：

```cron
0 * * * * cd /path/to/nanda-gis && /path/to/python tools/monitor_data_crawler.py \
  --tab 污水 --period 小时数据 --format json \
  --output tools/out/hourly_$(date +\%Y\%m\%d_\%H).json --quiet
```

## 运维交接（Java 侧）

### 平台侧对接信息

| 项 | 值 |
|---|---|
| 平台地址 | `http://112.26.9.236:32000` |
| 业务系统编号 | `SysCode=001` |
| 账号 | `jkq`（复用既有账号，未申请专用账号） |
| 采集范围 | 污水 + **实时数据** |
| 采集频率 | 1 分钟 |
| 平台固有数据延迟 | **2–3 分钟**（最新采样时间比平台当前时间早 2–3 分钟，属上报链路固有） |
| 平台服务器时钟 | 比标准时间**快约 2 分钟**，新鲜度判定用 HTTP `Date` 头校准 |
| 已知故障组合 | **废气 + 实时数据**：服务端直接返回错误页，适配器识别后不重试 |
| 站点规模 | 49 个站点 / 45 个企业编码（其中 4 家企业有两个排放口） |

凭据**不写在种子 SQL 里**：由管理员在「设备接入配置」页面录入一次，
与既有 `HTTP_GENERIC_JSON` / `HJ212_2017_TCP` 两条配置的做法一致，避免口令随脚本进版本库。
本期已确认**按明文存储**（不做加密），与既有配置同级。

### 需要运维补录的两项

1. **49 个站点的经纬度**（`gis_monitor_device.longitude` / `latitude`）。

   本期**有意置空**：水质监测专题页与「站点 × 指标」矩阵都不依赖坐标，
   大屏水质监测面板在无坐标时不做地图打点，仅提示「该站点尚未补录经纬度，暂不支持定位」。
   补录后大屏点位会自动生效，无需改代码。

2. **预警阈值**（`gis_device_metric_config.min_value` / `max_value`）。

   本期 6 个指标（流量、COD、氨氮、TOC、PH、总磷）的阈值**留空**，
   即留空不产生超标告警。需要启用时按指标逐条补 `min_value` / `max_value`，
   并把 `warning_enabled` 打开；`min_value` / `max_value` 都为空时不会误报。

### 调度器开关与「采集任务不执行」的排查

Java 侧采集由 `GisDevicePullScheduler` 驱动，**受独立开关控制**，默认关闭：

| 环境 | 配置项 | 当前值 |
|---|---|---|
| dev | `gis.device-pull-scheduler.enabled` | `true`（已导入种子并录入凭据后开启） |
| prod | `gis.device-pull-scheduler.enabled` | `false`（**部署后需按部署清单手工开启**） |

`fixed-delay` 只是**扫描**周期（默认 30 秒），真正的采集间隔由每个任务的
`collect_interval` 决定（污水实时任务为 60 秒）；扫描频率高于采集频率是安全的。

> ⚠️ 开关是 **Spring 启动期**条件（`@ConditionalOnProperty`），**改 yml 必须重启服务**才生效，不能热更新。

采集任务列表里看到「没有执行」时，按下面顺序排查（前三项是设计上的显式阻塞，都会在
`gis_device_collect_task.remark` 留下可读原因）：

1. **调度器开关**：`gis.device-pull-scheduler.enabled=false` → 一轮都不会扫。看启动日志有无
   `GisDevicePullScheduler` 注册；没有即开关未开。
2. **凭据未录**：`gis_device_access_config.auth_config` 为 `NULL` → 采集失败并写
   `remark='接入配置未录入平台凭据'`。由管理员在「设备接入配置」页面录入
   `{"username":"jkq","password":"…","sysCode":"001"}`（**明文**，与既有配置同级）。
3. **任务未到期**：`next_collect_time` 在未来 → 未到扫描窗口，属正常。手动执行用
   `runOnce`（仅 `collect_mode='PULL'` 的任务支持，非 PULL 会拒绝并提示
   「仅主动拉取采集任务支持手动执行」）。
4. **平台侧不可达/故障组合**：废气 + 实时数据是平台已知故障组合，会返回错误页；
   适配器识别后**直接失败不重试**，`remark` 会带上平台错误页摘要。

**验收标准**：开关打开并重启后，`gis_device_collect_task.last_result_status` 应在
1–2 分钟内由 `NOT_EXECUTED` 转为 `SUCCESS`，`last_collect_time` 按分钟推进，
`gis_monitor_data_latest` 稳定为 294 行（49 站点 × 6 指标）。
