# 设备类模块启用状态开关独立接口设计文档

- 日期：2026-09-23
- 作者：Liu Hao
- 关联变更：GIS-CHANGE-0199

## 1. 背景与问题

设备指标配置列表的「状态」列开关切换启用/禁用时报错（设备品牌、设备型号、指标编码、指标名称「不能为空」），实际并未修改任何数据。

现象链条：

1. 前端 `src/api/gis/device-metric-config/index.ts` 的 `deviceMetricConfigChangeStatus` 直接复用全量修改接口：`return deviceMetricConfigUpdate(data)`，请求体只有 `{ metricConfigId, status }`。
2. 后端 `GisDeviceMetricConfigController.edit` 标注 `@Validated(EditGroup.class)`，而 `GisDeviceMetricConfigBo` 的 `deviceBrand/deviceModel/metricCode/metricName` 均为 `@NotBlank(groups = {AddGroup.class, EditGroup.class})`。
3. 只传两个字段必然触发 Bean Validation 失败，请求在进入 Service 前就被拒。

即：**只改一个状态，却走了一套按「完整表单」建模的写入校验**，这是根因。

## 2. 影响面排查（同根因不止一处）

按「前端 `xxxChangeStatus` 是否复用 `xxxUpdate`」+「后端是否只有全量 `PUT` 接口」两个条件扫描 `src/api/gis/*/index.ts`：

| 模块 | 开关请求体 | 校验拦截点 | 报错 |
|---|---|---|---|
| device-metric-config | `{metricConfigId, status}` | Bo `@NotBlank` × 4（EditGroup） | 设备品牌/设备型号/指标编码/指标名称不能为空 |
| device-access-config | `{configId, status}` | Bo `@NotBlank`（configCode/configName） | 配置编号/配置名称不能为空 |
| device-collect-task | `{taskId, status}` | Bo `@NotBlank`（taskCode/taskName） | 任务编号/任务名称不能为空 |
| video-channel | `{channelId, status}` | Service `validEntityBeforeSave` | 通道编码/通道名称不能为空 |

其余带开关的模块（warning-rule、device-control-action、mqtt-topic-rule、device-bind、monitor-device 等）已有独立 `PUT /status` 接口，不受影响。这正说明：**项目已有成熟形态，是这 4 个模块漏做了**。

## 3. 方案

### 3.1 采用既有形态：新增 `PUT /gis/<module>/status`

与仓库内已有 12 个模块（`GisWarningRuleController#status`、`GisDeviceControlActionController#changeStatus`、`GisMqttTopicRuleController#changeStatus` 等）保持一致：

```java
@SaCheckPermission("gis:deviceMetricConfig:edit")
@Log(title = "设备指标配置", businessType = BusinessType.UPDATE)
@PutMapping("/status")
public R<Void> status(@RequestBody GisDeviceMetricConfigBo bo) {
    return toAjax(deviceMetricConfigService.updateStatus(bo.getMetricConfigId(), bo.getStatus()));
}
```

- **不加 `@Validated`**：该接口只接受两个字段，套 EditGroup 就会把问题原样带回来。
- **不加 `@RepeatSubmit`**：开关是幂等的轻操作，既有 `/status` 接口也都没有。
- **权限复用 `:edit`**：不新增权限码，因此**不需要任何菜单/权限 SQL**（避免再出现 GIS-CHANGE-0187 那种「接口有权限码、SQL 没初始化」的错位）。

### 3.2 Service 新增 `updateStatus`，只写状态列并清缓存

```java
@Override
public Boolean updateStatus(Long metricConfigId, String status) {
    GisValidationSupport.validStatus(status);
    GisDeviceMetricConfig update = new GisDeviceMetricConfig();
    update.setMetricConfigId(metricConfigId);
    update.setStatus(status);
    boolean flag = metricConfigMapper.updateById(update) > 0;
    if (flag) {
        metricConfigCacheService.clearAll();
    }
    return flag;
}
```

- 走 MP 的 `updateById` + 全局 `updateStrategy: NOT_NULL`，只写 `status` 一列，不触碰其它字段。
- **缓存必须清**：`GisDeviceMetricConfigCacheService` 缓存「品牌型号 → 启用指标配置」，状态从 0 改 1 后若不清缓存，监测数据写入仍会命中旧配置（`GisMonitorDataWriteServiceImpl` 依赖「启用」过滤）。接入配置同样有 `accessConfigCacheService`，改状态必须一起清。
- `GisValidationSupport.validStatus` 保证 `status` 只能取 `0`/`1`，与既有模块一致。

### 3.3 前端改为调用独立状态接口

```ts
enum Api {
  list = '/gis/device-metric-config/list',
  root = '/gis/device-metric-config',
  status = '/gis/device-metric-config/status',
}

export function deviceMetricConfigChangeStatus(
  data: Pick<GisDeviceMetricConfigForm, 'metricConfigId' | 'status'>,
) {
  return alovaInstance.putWithMsg<void>(Api.status, data);
}
```

页面 `handleChangeStatus` 与模板不动——签名（`Pick<Form, 'id' | 'status'>`）保持不变，因此调用方零改动。

### 3.4 各模块差异

| 模块 | Service 需清缓存 | 备注 |
|---|---|---|
| device-metric-config | `metricConfigCacheService.clearAll()` | 影响监测数据写入链路 |
| device-access-config | `accessConfigCacheService.clearAll()` | 影响上报解析时的配置查找 |
| device-collect-task | 无缓存 | 开关改的是 `status`（`enabled` 另有语义，不动） |
| video-channel | 无缓存 | 校验在 Service 而非 Bo，`updateStatus` 绕开 `validEntityBeforeSave` |

## 4. 不做的事

- **不改 `gis.sql`**：无表结构、无字典、无菜单权限变更。
- **不改 Bo 的分组**：把 NotBlank 从 EditGroup 拆出去会削弱全量修改的校验，且要动 4 个 Bo，风险大于收益。
- **不改前端整行回传**：需要列表行带全字段、且会把「改状态」变成「覆盖整行」，存在把旧数据写回的风险。

## 5. 验证口径

- 后端：4 个模块各新增 `updateStatus` 单测（只写状态、状态非法拒绝、清缓存）；控制器契约测试断言 `PUT /status` 路由、权限码、无 `@Validated`。
- 前端：4 个 API 模块的 `ChangeStatus` 改走 `Api.status`；schema 测试断言不再复用 `Update(data)`。
- 全量 `ruoyi-gis` 测试不新增失败项（与既有 7 失败 + 1 错误基线一致）。
