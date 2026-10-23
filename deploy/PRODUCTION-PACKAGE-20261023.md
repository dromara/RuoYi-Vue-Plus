# 完整生产包交付（2026-10-23）

## 本机文件

- `/Users/ahao/Downloads/nanda-gis-production-20261023.tar.gz`
- `/Users/ahao/Downloads/nanda-gis-production-20261023.tar.gz.sha256`
- 已组装目录 `/Users/ahao/Downloads/nanda-gis-production-20261023/`
- 包内详细说明 `部署说明.md`

大小：13,226,695,310 bytes（12.32 GiB）。

SHA256：`376d6cdc4a67ad23eb38c23358e132dadf3be0e9e090483248a38bbe12b5abd3`

## 范围

包内有651个最新前端生产静态文件、当前prod后端jar和8项离线amd64镜像、完整合并的MySQL/TDengine/GeoServer原始数据，694个文件在checksums.json中。

准确版本：MySQL8.4.9、TDengine TSDB3.4.2.5.community（原镜像ID，不能凭旧3.3.6.13模板拉取）、Kartoza GeoServer2.25.2运行快照、Redis8.6.3、EMQX5.2.1、Nginx1.31.1、pgsty MinIO2026-04-17。三服务数据合并自已验证的171/124压缩包。

数据库和GeoServer原凭据在私有deploy.env中保留，新中间件凭据随机生成；整个压缩包0600，必须安全传输，禁止提交Git/公开分享。

## 生产运行

上传压缩包及sha256到生产 `/data/packages`（禁止直接解压到 `/data/nanda-gis`）：

```bash
cd /data/packages
sha256sum -c nanda-gis-production-20261023.tar.gz.sha256
tar -xzf nanda-gis-production-20261023.tar.gz
cd nanda-gis-production-20261023

sh install.sh install \
  --confirm-overwrite OVERWRITE-TARGET \
  --accept-original-accounts \
  --external-writers-stopped
```

执行前必须挂载/data数据盘并暂停目标应用/采集及外部写入；命令会覆盖三服务数据并保留旧数据。普通用户通过su提权。Docker/Compose已装时应用安装不下载、不编译；未装Docker时init仍需要APT网络和Python3/GNU tar等基本工具。

安装默认 `/data/nanda-gis`；镜像导入、数据恢复、注册产物、健康检查均由install入口执行，不再需要手工SQL导入或前后端构建。

## 验证与边界

- 完整包压缩检查及最终SHA256重算通过；8项镜像ID及amd64架构确认。
- 前端生产构建、后端Maven package成功；4项bundle完整性测试、27项deploy回归测试通过；迁移测试通过（Mac权限tar测试跳过，已在隔离Linux验证）。
- 实际导出MySQL数据副本启动、原root容器网络登录、134张nanda_gis表验证通过。
- Kartoza快照+直接Tomcat入口副本126图层、WMS200验证通过。
- TDengine新监管入口在171的隔离副本原生amd64验证56531981条历史记录、REST及优雅退出0；源目录和原服务未改动。
- EMQX包内镜像ID与124在线镜像一致，在独立临时原生amd64容器中认证、共享订阅和拒绝错误密码验证通过。
- Mac ARM模拟整套amd64环境受到TDengine syscall156及EMQX QUIC库模拟器限制，未宣称整套安装入口在目标生产端已全流程执行。
- 未提供MinIO对象数据、生产TLS域名/证书、已有MQTT设备用户/ACL；包内文档明确这些现场接入边界。
- 生产服务器未登录、未上传、未执行覆盖安装。代码未提交。
