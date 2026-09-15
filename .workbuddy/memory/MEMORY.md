# nanda-gis 项目长期记忆

> 细则已拆分到 `reference/`，需要时再读：
> - `reference/gis-monitor-chain.md` — 监测数据链路 / 采集 / TDengine / 预警规则现状
> - `reference/web-and-build.md` — 前端规范 / 构建测试 / 既有失败基线

## 铁律（优先看）

1. **切库**：`@DS("tdengine")` 必须配 `@Transactional(propagation = NOT_SUPPORTED)`；TDengine Mapper 只允许 `GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService` 引用。
2. **TDengine 排序**：`order by <ts> desc` 不要追加次级键（6.1s → 0.12s）。
3. **TDengine 无关联**：`gis_monitor_history` tags 只有 `device_code`/`metric_code`，按其他维度筛历史须先在 MySQL 解析 `device_code` 集合。
4. **反向语义列**：`report_log_enabled` / `history_enabled`，`0`=是，`1`=否。
5. **采集间隔**：只有 `gis_device_collect_task.collect_interval`（秒）生效；改后**不要动 `next_collect_time`**，不用重启。
6. **字典缓存**：Redis `sys_dict` 是 hash 且永不过期；改 SQL 后须刷新缓存 + 前端整页刷新。`sys_dict_data` **无 `del_flag`**。
7. **协议字典两套**：`gis_device_protocol_type`（监测设备页/地图弹窗）与 `gis_device_access_protocol`（接入配置/原始数据页），新增协议两处都要加。新品牌/型号补 `gis_device_brand`/`gis_device_model`。
8. **OSS 引用**：新增保存 ossId 的列必须同步 `OssReferenceContributor`，否则文件被误判无引用而误删。
9. **⛔ 禁改区**：`largeScreen/content/main/tables/index.tsx` 的 `flyToPoint`，改前先问。
10. **测试**：必须 `-Dmaven.test.skip=false`；单模块跑 `-Dtest=` 还要加 `-Dsurefire.failIfNoSpecifiedTests=false`（否则 `ruoyi-common-core` 先因无匹配测试中断）；新测试打 `@Tag("local")` + `@Tag("dev")`；单模块带 `-am`。
11. **前缀注入风险已核**：改 `GisMonitorDataHistoryTaosMapper.xml` 的 where/order 要同步看 `GisTdengineSqlPolicyTest`。
12. **展示名补全**：VO 里的 `deviceName` 等展示名不是表字段，由 Service 用 `selectVoByIds` 批量回填（**别用 `selectVoList`**，它带部门数据权限，会把非本园区设备名补空）；列表一律不展示 `deviceId`。

## 架构

- `ruoyi-gis` / `ruoyi-system` 互不依赖，都只依赖 `ruoyi-api`。**跨模块 SPI / 共享契约放 `ruoyi-api`**，通用枚举与工具放 `ruoyi-common-core`。
- 栈：JDK 21 · MyBatis 3.5.19（mapper 可用 `#{point.field}`）· MyBatis-Plus 3.5.17 · MySQL 8 + TDengine + Redis。
- `./mvnw` 无执行权限 → 用系统 `mvn`（3.9.16）或 `sh mvnw`。

## 环境与 SQL

- dev：MySQL `192.168.1.171:3306/nanda_gis`、Redis `:6379` db0、TDengine `:6041`（均 root / `muniu@2022`）。
- TDengine 直连：`curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql` —— ⚠️ 必须用 `-d`，`--data-urlencode` 会编码坏 SQL。
- 基础脚本 `script/sql/`；增量 `script/sql/update/YYYY-MM-DD-描述.sql` **必须幂等**（`information_schema` + prepare/execute）。
- 逻辑删除列统一 `del_flag char(1) default '0'`。

## 提交与 openspec

- 两个仓库两个分支：主 `gis-v1.0.0`（nanda-gis）、前端 `gis-v2.0.0`（nanda-gis-web，独立 git 仓库）。
- 提交信息中文 + Conventional Commits（`feat(gis): …`），主变更与工具脚本分两个 commit。
- `openspec/changes/<change-id>/`：`proposal.md` / `design.md` / `tasks.md` / `specs/<capability>/spec.md`；收尾跑 `openspec validate <change-id> --strict` + `git diff --check`，实现后回填 `tasks.md` 勾选并如实记录偏差。

## 加密（ruoyi-common-encrypt）

- `@EncryptField` + Mybatis 加解密拦截器，开关 `mybatis-encryptor.enable`（**当前 false**）。
- ⚠️ `mybatis-encryptor.algorithm` 默认值 `BASE64`（只是编码）→ 启用必须显式改 AES/SM4 并配 `password` 密钥；密钥为空启动直接抛异常。
- ⚠️ 解密按**查询结果实际类型**取注解字段 → `selectVo*` 场景注解加在 **VO** 上（写入路径加实体）。
- `ENC_` 前缀机制对存量明文零影响，但存量明文**不会自动加密**；**种子 SQL 无法触发加密** → 凭据不进种子脚本。
- `@ApiEncrypt` + `CryptoFilter`（api-decrypt）是**传输层**加解密，与落库加密无关；`EncryptUtils` 可复用。

## 既有失败基线（2026-09-15，非新改动引入）

- 后端 `ruoyi-gis` 全量约 969 项 → **7 失败 + 1 错误**（明细见 `reference/web-and-build.md`）。
- 前端 `vue-tsc` **210** 项报错；`vitest run --dom` 全量 **469 通过 / 3 失败**。
→ 判断是否回归一律与上面两个基线比对，**不要要求全绿**。
