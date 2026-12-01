# nanda-gis 生产部署

目标：**Ubuntu 24.04 / x86_64 / Docker Engine / `docker compose` >= 2.20**。
普通用户执行脚本，源码构建使用当前用户；Docker 阶段通过 `su - root` 提权一次，不依赖 sudo 或 docker 用户组。每次命令单独提权，不保存 root 密码。脚本内部使用 Ubuntu 自带 Bash，支持 `sh deploy.sh`。

> 普通应用部署不执行 MySQL 业务 SQL、不清空现有数据。新增独立 [原始数据迁移流程](MIGRATION.md)：支持停服导出 MySQL、TDengine、GeoServer，显式确认后覆盖导入并保留旧目录。默认生产数据盘为 `/data/nanda-gis`，请先确认 `/data` 已挂载。

## 服务基准与核实范围

2026-10-23 对照仓库和本机镜像进行核查。尝试通过现有 SSH 配置读取 `192.168.1.171` 时，认证返回 `Permission denied (publickey,password)`；**未获取 171 的在线容器清单，以下不是在线环境克隆**。GeoServer 项目记录还指向 `192.168.1.124:18082`，测试依赖并非确认全部部署在 171。

| 服务 | 默认版本/实现 | 依据 |
|---|---|---|
| MySQL | 8.4.9 | `script/docker/docker-compose.yml` |
| Redis | 8.6.3 | 同上 |
| MinIO | pgsty RELEASE.2026-04-17T00-00-00Z | 同上，沿用项目选用的维护分支 |
| Nginx | 1.31.1 | 同上 |
| TDengine + taosAdapter | 3.3.6.13 | 本机缓存实际版本，已验证 GIS COMPOSITE KEY 语法 |
| MQTT | EMQX 5.2.1 | 项目文档要求 EMQX 5.x；本机缓存版本，不代表 171 在线版本 |
| GeoServer | 官方 2.28.2 + CJK 字体 | 新增部署基准；测试环境 GeoServer 精确版本尚未取得 |

镜像版本均可覆盖。TDengine 3.3.6.13 功能测试使用本机已缓存的 ARM64 镜像；Docker Hub 的精确标签/amd64 manifest 查询在本次网络环境返回连接重置，生产机仍需验证该 tag 可拉取。GeoServer 字体镜像按 `linux/amd64` 构建。投产前需确认组织的软件版本、漏洞修补及镜像供应链要求；特别是 EMQX 5.2.1 属于较早版本，应按现场标准评估升级并回归验证。需从 171 补充 `docker ps`、所用 Compose、GeoServer data_dir 和数据存储类型后，才能宣称与在线测试环境完全一致。不要将凭据提交到仓库。

PostGIS 不在当前发布链路必需清单：应用上传 Shapefile ZIP，由 GeoServer 原生存储处理。若迁移来的 GeoServer catalog 存在 PostGIS 存储，再单独配置该外部库。SnailJob、SnailAI、Monitor 客户端在当前 prod 配置关闭，GIS 自身调度不依赖它们，因此未默认启动。

## 1. 准备目录和配置

默认后端与前端仓库同级：

```text
/opt/src/nanda-gis/deploy/
/opt/src/nanda-gis-web/
```

或者在配置中填写绝对路径 `BACKEND_DIR`、`WEB_DIR`。前端链接不会随后端仓库自动包含源码，需单独上传/检出前端。

```bash
cd /opt/src/nanda-gis/deploy
cp deploy.env.example deploy.env
chmod 600 deploy.env
vi deploy.env
```

必须替换 `CHANGE_ME` 占位符：MySQL、Redis、MinIO、健康检查密码、JWT 随机密钥、TDengine、GeoServer 等。业务密码至少 12 位，JWT 密钥至少 32 位。内置 MySQL 使用独立 `DB_USERNAME=nanda` 业务账号，`MYSQL_ROOT_PASSWORD` 与 `DB_PASSWORD` **不是同一账号的密码**。数据库已有数据时，改环境变量不会自动修改 MySQL 用户密码。

配置格式是受限的字面量 dotenv：只允许模板中的 `KEY=VALUE`，可以使用外层单/双引号；`$`、`&`、`#` 不展开，不执行 shell。注释必须独立成行，不支持变量引用、行尾注释或多行值。不要使用 `source deploy.env`。所有部署设置只从此文件读取，不支持用同名 shell 环境变量临时覆盖；自定义文件使用：

```bash
DEPLOY_ENV_FILE=/opt/config/nanda-prod.env sh deploy.sh all
```

配置文件、脚本、Dockerfile 及其所在目录应仅允许受信任的部署人员写入：这些内容随后会参与 root 阶段。`deploy.env` 已加入 Git 忽略规则。

## 2. 初始化服务器与中间件

**需要从测试环境完整迁移时，不要先运行 `infra` 初始化空库。** 先看 [MIGRATION.md](MIGRATION.md)，执行 `init`、`prepare-migration`，再使用 `migrate.sh restore` 覆盖恢复。下面的 `infra` 初始化步骤适用于新空环境或已经完成数据恢复的环境。

```bash
sh deploy.sh init
sh deploy.sh check
sh deploy.sh infra
```

- `init`：Docker 不存在时配置 Docker 官方 APT 源并安装 Engine、Buildx、Compose；安装 curl/python3，启用 Docker，创建专属数据目录。已存在 Docker 但缺插件时只报错，不擅自替换安装。已有冲突软件包需先人工核实。可用 `DOCKER_APT_URL` 指定可信 HTTPS APT 源；镜像加速请人工合并现有 daemon 配置，脚本不重启 Docker 来写加速配置。
- `check`：只读校验，不启动、安装或修改服务。
- `infra`：`WITH_INFRA=1` 时启动 MySQL、Redis、MinIO、TDengine、GeoServer、EMQX，等待数据库/地图/Broker 健康，幂等创建 GIS MQTT 账号并验证真实 MQTT 连接。GeoServer 首次通过 `deploy/geoserver/Dockerfile` 构建字体镜像，需要访问官方镜像仓库和 Ubuntu APT。MinIO 仍需业务上传验证。`PULL_IMAGES=1` 会拉取中间件镜像，已有环境升级前先备份。
- TDengine 通过 `TAOS_ROOT_PASSWORD` 初始化账号；为适配官方入口 SQL 拼接，密码限制为 12~64 位字母、数字和下划线。连接密码通过 JDBC 配置单独传入，不拼入 URL。已有数据的改密需人工执行并同步配置。
- GeoServer 初始化管理员账号；已有 data_dir 的安全配置需与环境变量一致，官方镜像启动可能同步管理员设置，请先备份。必须另外更换默认 master password。必须恢复完整 catalog、工作区、图层组、SLD、Shapefile、GWC 缓存才能呈现原地图；新空容器不含测试环境业务图层。镜像包含 CJK 字体，避免中文标注静默缺失。仓库 `controlflow.properties` 属于可选调优，若启用须安装与 GeoServer 版本严格匹配的 control-flow 扩展；不会仅复制文件就声称限流已生效。
- EMQX 从启动起启用内置用户库，空库拒绝匿名连接。脚本仅创建缺失的平台用户，不重置已有密码；ACL 默认只允许该平台账号，设备账号和逐 Topic ACL 必须人工配置。平台使用 `$share/gis-access/#`，故其读取范围较宽。Dashboard 仅绑定回环，禁止配置已移除的 `/gis/mqtt/auth`、`/gis/mqtt/acl` 回调。

默认数据目录为 `/data/nanda-gis`。`init` 不接管已有非空目录；数据覆盖必须使用显式迁移命令。不要把 `DATA_ROOT` 设成整个 `/data` 或旧 `/docker`。已有 `deploy.env` 不会自动改写，请合并新默认值；改路径本身不会搬移旧数据或旧版本快照：

```text
/data/nanda-gis/
├── .deployment-owner
├── mysql/data
├── redis/{data,conf}
├── minio/data
├── tdengine/{data,log}
├── geoserver/data
├── mqtt/{data,log,conf}
├── server/{logs,temp}
├── nginx/{conf,html,cert}          # conf/nginx.conf 首装后由现场管理；html 由发布流程按版本同步
├── releases/<版本>/{web,config,deploy.env,docker-compose.yml,ready}
└── .nanda-gis-deploy/{current-tag,previous-tag,pending-tag,failed-tag,deploy.lock}
```

### 数据库导入（人工操作）

仓库 `script/sql/gis.sql` 含 `DROP TABLE`；增量目录有清理/修复 SQL，不能把所有文件按日期盲目执行。推荐先备份、审核并导出与当前应用兼容的完整数据库，再导入新建空库。脚本不会挂载 SQL 初始化目录，也不会自动操作旧数据库。

内置 MySQL 启动后，进入 root shell，使用实际 `APP_NAME` 查找容器，导入**已确认目标为空、内容已审核**的生产备份：

```bash
su - root
# 默认 APP_NAME=nanda-gis；自定义项目名请替换标签。
MYSQL_CID=$(docker ps -q --filter label=com.docker.compose.project=nanda-gis --filter label=com.docker.compose.service=mysql)
# 必须确认这里恰好匹配一个容器，再导入自己的备份路径。
docker exec -i "$MYSQL_CID" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$MYSQL_DATABASE"' < /绝对路径/已审核的生产备份.sql
exit
```

生产备份若包含其他 `USE`/`CREATE DATABASE` 指令、跨库引用或授权语句，应先检查，不能仅靠命令末尾的数据库名限制其范围。新空库也可以按项目实际模块选取基础脚本、所需增量脚本，但必须在预生产验证结构和菜单数据完整。

### 外部中间件

设置 `WITH_INFRA=0`，修改 DB/Redis、TDengine、GeoServer、MQTT 的地址和凭据，跳过 `infra`；六种中间件均不会本地启动。TDengine 账号必须具备创建库/超级表及读写权限。GeoServer 后端地址填写 `GEOSERVER_URL`，浏览器地址默认 `GEOSERVER_PUBLIC_URL=/geoserver`。发布时 Nginx 地图代理会按 `GEOSERVER_URL` 生成，所以不要在地址内嵌凭据或查询串。外部 EMQX 用户和 ACL 由管理员预先配置。容器中的 `127.0.0.1` 是容器自身，不是宿主机。

## 3. 构建与发布

源码构建需要 JDK 21+、Maven 3.9+（或 Maven Wrapper）、Node.js 22.18+/24、pnpm 11+。建议使用前端 `packageManager` 指定的 pnpm 版本。脚本不自动安装这些构建工具，不执行 `npm -g` 或修改用户全局环境。

前端使用 `pnpm install --frozen-lockfile`。当前前端仓库忽略了锁文件：上传源码时务必带上已经验证的 `pnpm-lock.yaml`，否则脚本会停止。不要在生产用非冻结安装绕过依赖漂移问题。

```bash
# 数据库准备完成后，普通用户执行：
sh deploy.sh all
```

后端以 `-Pprod -pl ruoyi-admin -am` 构建，部署时强制 `SPRING_PROFILES_ACTIVE=prod`。构建跳过测试，应提前在 CI 完成测试。

若已有可信 CI 产物，设置 `BUILD_BACKEND=0`、`BUILD_FRONTEND=0`：

- jar 放到 `${BACKEND_DIR}/ruoyi-admin/target/ruoyi-admin.jar`；保留 Dockerfile 和 `.dockerignore`；
- 前端放到 `${WEB_DIR}/dist/`，必须包含 `index.html`；
- 此时生产主机不需要 Java/Maven/Node/pnpm，但仍需要 Docker 构建后端镜像；不是镜像离线导入脚本。

自动版本名为时间戳和后端 Git 短 SHA，前后端产物保存在同一版本目录；前端有独立仓库，请提前确认两边版本配套。也可以填写 `IMAGE_TAG`，但每次新构建必须使用不同的 tag。已有镜像或版本目录绝不覆盖。后端镜像固定构建为 `linux/amd64`，可通过 `BASE_IMAGE` 替换运行时 JDK 镜像。

发布流程：保存产物和配置快照、构建镜像、启动/检查中间件、重建后端、使用 Basic Auth 检查 `/actuator/health` 顶层 `status=UP`、校验 Nginx、重建 Nginx 并检查 `index.html`。全部通过后才更新成功记录。普通应用发布不主动拉取中间件镜像，并使用 `--no-recreate` 保留现有中间件，避免应用回滚顺便降级时序库或重置地图服务。中间件配置/版本变更必须显式执行 `infra` 并单独验收，不能依赖应用回滚恢复中间件。

## 4. 运维与回滚

```bash
sh deploy.sh status
sh deploy.sh logs server
sh deploy.sh logs nginx
sh deploy.sh build       # 只制作版本，不切换应用
sh deploy.sh start       # 待发布版本优先，否则当前成功版本
sh deploy.sh restart     # 重启当前成功版本
sh deploy.sh rollback
sh deploy.sh stop        # 停止本项目全部容器，不删除数据
sh deploy.sh health      # 只读健康巡检（容器/Redis/后端/Nginx/磁盘）
sh deploy.sh monitor-install  # 安装并启用 systemd 每分钟巡检（需要 root）
```

版本快照包括前端、后端配置、Compose 和环境文件；`restart` **不会读取源码目录的新配置**。修改 `deploy.env`、Nginx 或后端外置配置后，应构建并发布一个新版本（可复用 jar/dist）。

发布失败会保存 `failed-tag`，保留现场供排障，命令返回非零，不自动恢复或删除容器：

- 已有成功版本时，`rollback` 恢复最近成功版本；
- 没有失败记录时，`rollback` 切换上一成功版本；
- 首次发布失败，没有可回滚版本，查看日志、修复后制作新版本；
- `status/logs/stop` 不依赖成功版本存在，不安装 Docker、不改运行配置；
- 回滚不恢复数据库、对象存储或证书，也不能保证跨版本 SQL 兼容；数据库变更必须有单独回退方案。

发布加了文件锁，防止多个 root 部署阶段同时修改状态。普通用户源码构建阶段不持锁，不要在同一源码目录同时运行多个构建。

### 健康巡检与监控

`sh deploy.sh health` 只读检查 Compose 容器状态、Redis `PONG` 与 AOF/RDB 写入状态、后端 `/actuator/health` 的顶层 `status=UP`、Nginx 首页与 `/prod-api` 后端转发、`DATA_ROOT` 磁盘使用率；退出码 0 表示通过，1 表示存在故障。

`sh deploy.sh monitor-install` 将 `deploy/healthcheck.py` 安装到 `/usr/local/sbin/<APP_NAME>-health`，并创建、启用 `<APP_NAME>-health.service` 与 `<APP_NAME>-health.timer`（每分钟执行一次）。检查结果写入 systemd journal，可用 `journalctl -u <APP_NAME>-health.service` 查看。巡检脚本根据 `DATA_ROOT/.<APP_NAME>-deploy/current-tag` 自动读取当前成功版本的 `deploy.env`，发布新版本后无需改定时器配置。

Redis 配置模板默认启用 `aof-load-truncated yes` 与 `aof-load-corrupt-tail-max-size 1048576`（1 MiB，单位为字节），用于容忍异常断电造成的少量 AOF 尾部零填充；Compose 中 Redis 健康检查同时校验 `aof_last_write_status:ok`，后端和 Nginx 也配置了容器级健康检查。上述检查只代表服务可用性，业务功能仍需按上线验收清单验证。

## 5. GIS 服务与上线验收

- TDengine、GeoServer、EMQX 已纳入 `infra`，应用内使用服务名连接，不沿用测试内网 IP。
- MQTT 默认启用；`MQTT_CLIENT_ID` 必须唯一。设备明文端口默认仅回环绑定，正式接入时明确配置 `MQTT_BIND_IP`，限制来源；需要 TLS 时先在 Broker 配置 TLS 监听及客户端 SSL 参数，不能将当前明文端口直接视为安全公网入口。
- Nginx `/wmsUrl` 转发到 GeoServer GWC WMS，`/geoserver/wms` 用于浏览器预览，保留查询参数；其余 GeoServer 管理接口不对外代理。默认地图读取端点是匿名可访问，包含敏感地理信息时必须增加网关鉴权/网络限制及 GeoServer 图层访问规则。
- 后端新增 `gis.geoserver.public-url`，未配置时保持原行为；使用预构建 jar 必须包含这次修改，否则预览仍可能返回内部 Docker 地址。已有数据库保存的绝对预览 URL 不会自动重写，需重新发布/刷新图层元数据。
- MinIO 的创建不等于应用已经连接对象存储。对象存储账号、桶、endpoint、浏览器可访问域名通常由系统后台/`sys_oss_config` 管理，应检查数据库配置并验证文件上传下载；脚本不修改该表、不创建桶。
- 设备采集、预警计算等功能仍沿用生产 profile 配置，应用启动前确认生产数据库中的采集任务/设备凭据，不要直接连接未审核的数据副本。
- 更换 JWT 密钥会使旧登录失效。前端 RSA 配置与后端接口加密配置要配套，浏览器中的密钥不能代替 HTTPS。

健康探针通过只代表应用 HTTP 健康，不代替业务验收。上线后检查登录、GIS 地图、上传下载、TDengine 历史数据、MQTT/HJ212 设备接入和预警任务。

## 6. HTTPS、端口与日志

默认 HTTP；将证书放入 `${DATA_ROOT}/nginx/cert`，启用 Nginx 配置中 443 监听并在 compose 中补回 443 映射（默认不映射，避免与宿主其他服务冲突）。默认配置保留本机 HTTP 健康检查路径；若自定义强制 HTTPS 重定向，应同步调整探针，不要以重定向成功替代 HTTPS 验证。

端口：
- 内网 Nginx：`WEB_HTTP_PORT`（默认 80）；外网统一入口：`WEB_HTTP_EXTRA_PORT`（默认 9090），由网络侧 NAT 把唯一外网端口映射到它（如 外网4290 → 内网9090）；
- HJ212：9021/tcp，按设备来源限制；
- SL651：9022/tcp，按设备来源限制；
- 后端 8080、MinIO API 9000、MinIO 控制台 9001、TDengine 6041、GeoServer 18082、EMQX Dashboard 18083 默认仅绑定 `127.0.0.1`；MySQL、Redis 不映射主机端口；MQTT 1883 也默认仅回环，按需显式开放；
- MinIO API 如需外部访问，可调整 `MINIO_BIND_IP` 并配置域名/TLS；控制台仍只绑定回环，可通过 SSH 隧道访问。
- 视频流媒体端口不由本部署脚本管理：由独立 Compose 项目 `starstream-nanda` 发布 60011/tcp（管理台、API、HTTP-FLV/HLS、WebRTC 信令）、60002/tcp+udp（RTMP/SRT 推流）、9002/tcp（WebRTC 媒体）、45060/tcp+udp（国标 SIP）与 60001/tcp（国标媒体）；其数据库与内嵌 SRS 内部端口不映射宿主机。

Nginx 配置与静态文件由宿主机 `${DATA_ROOT}/nginx` 持久管理：`conf/nginx.conf` 在首次初始化时按模板渲染（含 `GEOSERVER_URL`、`M7S_HTTP_TARGET` 注入）生成，之后不随发版覆盖，现场可直接修改后 `nginx -t && nginx -s reload`；`html` 每次发布用版本产物原子替换，也支持手工放置新增应用前端。模板已启用动态 gzip（大 JSON 响应压缩，SSE 除外）。

**流媒体已由星流 StarStream 接管，M7s 相关配置属历史遗留。** 原宿主机 M7s 服务已下线，`M7S_HTTP_TARGET` 保留为空并建议维持现状：非空时生成的 `/flv/`、`/index/api/webrtc` 以及 `/admin/`、顶级 `/api/` 转发在 M7s 下线后没有可用上游。生产现场 `conf/nginx.conf` 是首次渲染后持久保留的，可能仍带这批路径，清理或改造前不要对外宣称视频路径可用。星流以独立 Compose 项目部署、自带 Web 入口与媒体端口，不经本 Nginx 转发，其端口与入口见 `外网端口开放清单.md`。

Docker 发布端口可能绕过 UFW 默认规则，需结合云安全组和 Docker 支持的防火墙链限制来源；脚本不更改防火墙。Nginx 在公网阻止 actuator，只通过本机后端端口认证访问。

容器日志使用 `json-file`，每文件 20 MB、最多 5 个；Nginx 日志写 stdout/stderr。后端文件日志位于 `server/logs`，还应检查项目 Logback 的保留策略。

## 7. 备份与验证

发布不会删除数据、旧镜像或历史版本。备份数据库应使用经过验证的逻辑备份/一致性快照；**不要将运行中 MySQL 数据目录的直接复制视为可恢复备份**。同时备份 MinIO 数据、Redis 持久化、TDengine 历史数据、GeoServer 完整 data_dir（包括安全配置和外部 SHP 路径）、EMQX 用户库/ACL、证书、环境文件和版本快照。历史目录含明文运行密码，默认只允许 root 读取，不要上传公共仓库。

本地回归检查（不启动生产容器）：

```bash
bash -n deploy/deploy.sh
python3 deploy/test_deploy.py
python3 deploy/test_healthcheck.py
# 模板解析检查，不代表占位值可直接投产：
docker compose --env-file deploy/deploy.env.example -f deploy/docker-compose.yml --profile infra config -q
```

测试替代外部 Docker/root 命令以验证失败传播、版本状态、配置字面量和回滚逻辑；本机有 Nginx 时还会启动临时本地代理测试 `/wmsUrl` 转发和管理端点阻断。

可选真实中间件冒烟测试会启动临时容器、随机回环端口和内存数据目录，结束后删除测试容器，不接触生产数据：

```bash
python3 deploy/smoke_middleware.py mqtt
python3 deploy/smoke_middleware.py tdengine
# 先完成 GeoServer 字体镜像构建，再验证 amd64 启动及中文字体：
python3 deploy/smoke_middleware.py geoserver
```

实际 Ubuntu 安装、完整数据库恢复和生产业务联调仍需在目标环境验收。
