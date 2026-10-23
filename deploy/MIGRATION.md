# MySQL / TDengine / GeoServer 原始数据迁移

## 范围与原则

生产持久化根目录默认固定为 **`/data/nanda-gis`**，使用 `/data` 大容量盘。迁移临时解包、被覆盖的旧目录也放在同一盘的 `.migration/` 下。先用 `findmnt -T /data`、`df -h /data` 确认磁盘已挂载；不要在未挂载时往根盘上的空 `/data` 写数据。

入口为 `sh migrate.sh`，内部 Python3 + GNU tar，普通用户通过 `su` 提权。命令在数据所属的 Linux 服务器本地执行，不代管 SSH 密码，不自动连接 171 或生产机。

采用**停服冷备、完整目录复制**，不导出 CSV、不重新创建图层、不用 SQL 合并覆盖：

- MySQL：完整 datadir，包含所有数据库、表、索引、存储过程/事件及系统用户库。它是整个实例的迁移，**不是仅覆盖 nanda_gis 一个库**。
- TDengine：完整数据目录，包含数据库、超级表、子表、WAL、节点及账号元数据；仅支持单节点。
- GeoServer：完整 `data_dir`，包含 catalog、工作区、存储、图层、图层组、SLD、security、位于其中的 SHP/GWC 数据。额外的数据目录必须显式列入 `paths`，保持容器内运行路径不变。
- 不迁移 Redis、EMQX 和 MinIO 对象数据。本次需求限定三项服务；如果 MySQL 附件记录引用测试 MinIO，对象本体也需要另做迁移，复制数据库不会复制附件。

恢复为**替换整个目录**：目标旧数据中有、源数据中没有的文件不保留在新目录；原目标完整目录移到 `previous/`，可以按日志回退，不执行 `rm -rf` 清空数据库。源、目标在操作完成后都保持停机；验收前不会自动重启应用。

## 硬性兼容要求

1. MySQL、TDengine 必须相同版本、相同架构；两端均是 Docker 时，要求相同镜像 ID（不是仅 tag 相同）。需要时在源端 `docker image save`，在目标端 `docker image load`，再用相同镜像创建目标容器。镜像导入须按组织要求验证来源。
2. MySQL 必须单实例、非复制/集群方案，`lower_case_table_names` 必须一致。加密表空间 keyring、外部 tablespace、插件和自定义配置需要逐一核实并迁移；存在这些情况不能只复制默认 datadir 后忽略其余依赖。源账号权限、server UUID 都会保留，不能把两端误加入同一个复制拓扑。
3. TDengine 仅支持单节点冷迁移，目标 `SHOW DNODES` 对应的 `FQDN:原生端口` 必须保持不变。设置 `TDENGINE_FQDN`、`TDENGINE_NATIVE_PORT` 保留源节点身份，通过 Compose 内部 DNS 别名解析到新容器。**不能直接改 dnode 元数据中的 IP/节点名**。源端使用裸 IP、集群、多磁盘或无法在目标保留节点身份时，此模式应停止，另用与版本匹配的 taosdump 逻辑迁移方案。
4. GeoServer 版本需与源端一致；扩展/JAR、字体、Java/Tomcat 兼容性也要一致。镜像默认 2.28.2 不代表源端就是该版本。源端若是 systemd/Tomcat，`version` 必须填写实测版本。`GEOSERVER_DATA_DIR` 可设为源运行路径；例如源 catalog 使用 `/opt/maps/data_dir`，目标仍在该容器路径挂载 `/data/nanda-gis/geoserver/data`。
5. MySQL、TDengine、GeoServer 原有账号/密码随数据保留。恢复不会将密码改成模板值，也不会自动授予新的数据库账号权限。应用连接配置应先使用源端有效凭据。若源 MySQL root 限定旧网段且无法从新容器网络登录，需用保留的本机管理权限显式审核并调整授权，脚本不自动放宽权限。
6. 恢复前后所有应用、定时采集、外部 ETL、管理员操作都应暂停并隔离写入口。多个源主机的导出必须属于同一个协调好的停写窗口。脚本不能证明未知远端写入者已暂停，配置中的确认开关表示操作人员已完成核查，不是自动检测结果。

## 1. 准备源配置（171，以及实际 GeoServer 主机）

```bash
cp migration.source.example.json migration.source.json
chmod 600 migration.source.json
vi migration.source.json
```

配置字段：

- `writers`：列出所有应用/采集写入进程，`kind` 为 `docker` 或 `systemd`，`name` 是真实容器名或 service unit。先停止这些进程，再停数据库和地图服务。不要保留模板占位名称。
- `services`：只保留**当前主机上的**服务。171 若只有 MySQL/TDengine，则删除 geoserver 项；地图主机配置只保留 geoserver。
- `paths[].host`：真实宿主机数据目录（绝对路径、禁止符号链接）；`paths[].runtime`：容器内/服务实际运行路径。Docker 会检查该目录是否真的对应容器挂载，防止备份错目录。
- `paths[].id`：三服务所有路径中唯一；源目标 ID 必须一致。
- `version`：实际软件精确版本，不是随便填模板默认值。
- TDengine 的 `endpoint`：实际单节点 `SHOW DNODES` 的 endpoint。
- 审核存储完整性后设各服务 `storage_reviewed=true`；审核 GeoServer 外部数据及图标等引用后设 `geoserver_catalog_reviewed=true`。
- 冻结应用及外部写入后，设置 `external_writers_fenced=true`。

目录之外的 GeoServer SHP、栅格、缓存、图标应增加独立 `paths` 项，例如：

```json
{"id":"geoserver-shapes","host":"/srv/shapes","runtime":"/srv/shapes"}
```

目标 host 可改为 `/data/nanda-gis/geoserver/shapes`，但 runtime 仍需 `/srv/shapes`，并在实际 GeoServer 容器中配置对应挂载。当前 Compose 默认只有 data_dir，额外路径须明确加入 Compose 文件，脚本不会猜测或自动改 catalog。嵌套挂载、绝对/向上跳转符号链接会被拒绝，需先审核整理；不会默默跳过数据。GeoServer 外部 PostGIS/JDBC/远程 URL 存储会阻断导出，因为不在三项本地目录迁移范围内。

## 2. 停服导出

源服务器（路径选用有足够空间的数据盘）：

```bash
sh migrate.sh export \
  --config /opt/src/nanda-gis/deploy/migration.source.json \
  --output /data/migration/source-171 \
  --confirm-stop STOP-SOURCE
```

导出过程：预检查目录/镜像/存储 → 停止 writers 和服务 → 验证无运行容器挂载这些目录 → GNU tar 保留字节、数字 UID/GID、权限、时间、ACL/xattr、稀疏文件 → SHA256 和归档路径检查 → 写 manifest。

服务优雅停止失败、发生 OOM/强杀、空间不足、归档危险链接等会失败并保留现场。不会自动启动源服务。停写窗口结束后由操作者按数据库、地图、应用顺序恢复；不要提前启动导致跨主机快照不一致。导出不是在线备份，耗时取决于全部数据量。

输出为普通目录：

```text
source-171/
├── mysql-data.tar
├── tdengine-data.tar
└── manifest.json
```

用 SSH/SCP/rsync 等安全通道将完整目录复制到生产的 `/data/migration/`；压缩、传输密码、网络断点续传由现有运维工具负责。归档含全部账号/业务数据，默认 root-only；不要上传公共仓库或不可信网盘。SHA256 检测传输损坏，不是来源签名：只导入可信操作人员生成并安全传送的备份。

### 分机导出的合并

GeoServer 在其他服务器时，在相同停写窗口导出另一包，传到生产后：

```bash
sh migrate.sh merge \
  --bundle /data/migration/source-171 \
  --bundle /data/migration/source-geoserver \
  --output /data/migration/full-test-data
sh migrate.sh verify --bundle /data/migration/full-test-data
```

`merge` 不停止服务、不改源包；会复制并校验全部归档。拒绝重复服务/路径及缺失服务。三项都在一机时可直接恢复完整单包。`verify` 支持检查单机的部分包，`restore` 强制要求三服务齐全。

## 3. 生产准备（不要先初始化空数据库）

确认 `/data` 已挂载，配置 `deploy.env`：

```dotenv
DATA_ROOT=/data/nanda-gis
DATA_RESTORED=true
GEOSERVER_PRESERVE_SECURITY=true
# DB_USERNAME/DB_PASSWORD/MYSQL_ROOT_PASSWORD/TDENGINE_PASSWORD/GEOSERVER_* 使用源数据有效账号
# MYSQL_IMAGE、TDENGINE_IMAGE 与源端镜像完全一致
# GeoServer 使用与源版本相同、带 migration-entrypoint.sh 的字体镜像
# TDENGINE_FQDN、TDENGINE_NATIVE_PORT 保持源单节点身份
# GEOSERVER_DATA_DIR 保持源运行目录路径
PULL_IMAGES=0
```

迁移模式允许沿用原数据库密码长度及原 MySQL root 账号，不会减弱 Redis、JWT、EMQX 的新配置要求。只用于忠实迁移；验收后单独轮换生产凭据。GeoServer `fonts-v2` 入口在 `GEOSERVER_PRESERVE_SECURITY=true` 时不执行官方管理员账号覆盖；目录必须已有 `global.xml` 和 `security/`，否则拒绝启动。

```bash
sh deploy.sh init
sh deploy.sh prepare-migration
cp migration.target.example.json migration.target.json
chmod 600 migration.target.json
vi migration.target.json
```

`prepare-migration` 只拉取/构建镜像、创建停机容器，不启动数据库。如果使用 `PULL_IMAGES=0`，先安全导入源镜像。目标容器已存在时不覆盖它；必须用 `docker inspect` 核对镜像、挂载、TDengine 节点名。配置中的版本必须实测或由已验证的源镜像确定。

目标 JSON 填真实容器名、相同 paths ID 和 runtime；host 改成 `/data/nanda-gis/...`。`writers=[]` 仅适用于确实还没有应用/采集进程的新环境；覆盖已有生产时必须列出全部写入进程并隔离外部写入。

恢复所需剩余空间至少为**解包后数据量 + 10% + 1GiB**，另加已经放在盘上的迁移包。旧目标数据不删除，而是同盘 rename 保留；三个目标路径不能是其他文件系统的独立挂载点。大量稀疏文件时空间检查按逻辑大小保守估算。

## 4. 覆盖导入

以下命令会停止指定目标服务并替换三项数据，必须核对目标路径再执行：

```bash
sh migrate.sh restore \
  --config /opt/src/nanda-gis/deploy/migration.target.json \
  --bundle /data/migration/full-test-data \
  --data-root /data/nanda-gis \
  --project nanda-gis \
  --confirm-overwrite OVERWRITE-TARGET \
  --accept-original-accounts
```

先验证完整包、校验和、归档路径、版本/架构/镜像、TDengine endpoint、MySQL大小写设置、数据卷和磁盘空间。全部暂存解包完成后才停止目标，写日志并逐目录替换。任何可捕获的目录替换错误会尝试恢复已移动的旧目录；如果磁盘损坏/掉电/恢复过程中再次失败，依据 journal 人工检查，不承诺跨目录的原子事务。

```text
/data/nanda-gis/.migration/<时间-随机号>/
├── staged/              # 暂存或回退后保留的新数据
├── previous/            # 被覆盖前的完整旧数据
├── target-config.json
├── manifest.json
└── journal.json
```

完成后仍停机。先核对配置使用源账号及运行路径，再执行 `sh deploy.sh infra` 检查中间件；GeoServer 版本、插件和原管理员账号必须可用。确认数据量、表、图层/图层组、SLD、地图预览、历史查询及权限后执行 `sh deploy.sh all` 发布应用。

“原封不动”是归档及覆盖时保留原始字节/元数据，不意味着服务启动后不写日志、WAL、缓存或运行状态。配置中的旧地址、绝对 URL、账号不会自动替换成新生产地址，这些应作为迁移后的独立、可审核变更。

## 5. 覆盖回退

不要把应用 `deploy.sh rollback` 与数据回退混淆。需要恢复被覆盖的原目标目录时：

```bash
sh migrate.sh rollback \
  --journal /data/nanda-gis/.migration/<实际批次>/journal.json \
  --data-root /data/nanda-gis \
  --project nanda-gis \
  --confirm-overwrite OVERWRITE-TARGET
```

会按保存的目标配置停止进程，将导入的新目录移回 `staged/`，旧目录恢复原位，继续保持停机；两套目录均不删除。恢复前的 `deploy.env`、容器镜像、GeoServer 入口模式和权限由操作者同步回退。只对自己的最近迁移批次操作，不能跨批次随意交叉回退。

## 验证

```bash
python3 deploy/test_migration.py
python3 deploy/test_deploy.py
bash -n deploy/migrate.sh
```

单测覆盖损坏归档、路径穿越、危险链接、目标越界、镜像不匹配、节点名不匹配、替换异常恢复、旧目录保留和多机合包。不代替在源端实际版本上做一次预生产完整还原。当前会话未登录 171 导出真实数据，也未在生产执行任何覆盖。
