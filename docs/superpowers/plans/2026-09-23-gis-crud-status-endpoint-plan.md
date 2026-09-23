# 设备类模块启用状态开关独立接口实施计划

- 日期：2026-09-23
- 关联设计：`../specs/2026-09-23-gis-crud-status-endpoint-design.md`
- 关联变更：GIS-CHANGE-0199

## 执行清单

### 后端（nanda-gis）

- [x] Task 1：设备指标配置
  - [x] `IGisDeviceMetricConfigService` 新增 `updateStatus(Long metricConfigId, String status)`
  - [x] `GisDeviceMetricConfigServiceImpl` 实现：校验状态 → 只写 status → 清 `metricConfigCacheService`
  - [x] `GisDeviceMetricConfigController` 新增 `PUT /status`（权限 `gis:deviceMetricConfig:edit`，无 `@Validated`）
- [x] Task 2：设备接入配置
  - [x] `IGisDeviceAccessConfigService` / `GisDeviceAccessConfigServiceImpl` 新增 `updateStatus`（清 `accessConfigCacheService`）
  - [x] `GisDeviceAccessConfigController` 新增 `PUT /status`（权限 `gis:deviceAccessConfig:edit`）
- [x] Task 3：设备采集任务
  - [x] `IGisDeviceCollectTaskService` / `GisDeviceCollectTaskServiceImpl` 新增 `updateStatus`（无缓存）
  - [x] `GisDeviceCollectTaskController` 新增 `PUT /status`（权限 `gis:deviceCollectTask:edit`）
- [x] Task 4：视频通道
  - [x] `IGisVideoChannelService` / `GisVideoChannelServiceImpl` 新增 `updateStatus`（无缓存，绕开 `validEntityBeforeSave`）
  - [x] `GisVideoChannelController` 新增 `PUT /status`（权限 `gis:videoChannel:edit`）
- [x] Task 5：后端测试
  - [x] `GisDeviceMetricConfigServiceImplTest` 补 updateStatus 用例（只写状态列、非法状态拒绝、成功清缓存）
  - [x] 新增 `GisCrudUpdateStatusTest` 统一覆盖接入配置/采集任务/视频通道的 updateStatus（未按模块拆分文件）
  - [x] 新增 `GisCrudStatusEndpointPolicyTest` 控制器契约测试，断言四模块 `PUT /status` 路由、权限码、无 `@Validated`；红绿逆向校验已做（加回 `@Validated(EditGroup.class)` 后立即变红）
  - [x] JDK25 `ruoyi-gis` 全量 1215 项 / 7 失败 + 1 错误，失败文件清单与改动前基线（1202 项 / 同样 7+1）逐项一致，新增 13 项全部通过

### 前端（nanda-gis-web）

- [x] Task 6：API 改走独立状态接口
  - [x] `src/api/gis/device-metric-config/index.ts`：新增 `status = '/gis/device-metric-config/status'`，`ChangeStatus` 改用 `putWithMsg(Api.status, data)`
  - [x] `device-access-config`、`device-collect-task`、`video-channel` 同改
- [x] Task 7：前端测试与静态检查
  - [x] 新增 `src/views/gisControl/phase3/__tests__/crud-status-api.test.ts`，断言四模块 `ChangeStatus` 走 `putWithMsg(Api.status, data)` 且不再复用 `Update(data)`
  - [x] 前端聚焦 4 项通过；全量 482 通过 / 3 失败与基线（478 / 同样 3，均为 global-search/enterprise/map-popup-simulator 既有失败）一致；改动路径 ESLint 无诊断

### 收口

- [x] Task 8：验证与文档
  - [x] 双仓库 `git diff --check` 通过
  - [x] `GIS-DESIGN-CHANGES.md` 记录 GIS-CHANGE-0199
  - [x] `.codex/skills/gis/SKILL.md`「当前进度」更新、`GIS-INTEGRATION-PITFALLS.md` 追加复盘
  - [x] 本计划清单全部勾选
