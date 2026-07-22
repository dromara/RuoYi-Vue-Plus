# GIS Device Brand Model Dict Design

## Goal

设备指标配置和监测设备表单中的设备品牌、设备型号字段改为字典下拉，减少自由文本录入带来的匹配不一致。

## Scope

- 新增两个 GIS 字典类型：
  - `gis_device_brand`：设备品牌，初始项 `SCJ`
  - `gis_device_model`：设备型号，初始项 `RTU01`
- 前端 GIS 字典常量和共享 options 接入两个新字典。
- 设备指标配置页：
  - 查询表单的设备品牌、设备型号改为 `Select`。
  - 编辑表单的设备品牌、设备型号改为 `Select`，选中监测设备后继续自动回填并禁用。
  - 列表和详情按字典 label 展示。
- 监测设备表单：
  - 新增/编辑表单的设备品牌、设备型号改为 `Select`。
  - 详情按字典 label 展示。

## Architecture

不改变 `gis_monitor_device.device_brand`、`gis_monitor_device.device_model`、`gis_device_metric_config.device_brand`、`gis_device_metric_config.device_model` 的数据库字段类型和后端业务匹配逻辑。前端仍提交字符串字典值，后端继续按已有字符串精确匹配。

字典数据沿用现有 SQL 初始化方式：`script/sql/gis.sql` 覆盖完整初始化，`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql` 覆盖三期增量初始化。

## Data Flow

1. 后端 SQL 初始化 `sys_dict_type` 和 `sys_dict_data`。
2. 前端启动或页面进入时通过现有字典机制加载 `gis_device_brand` 和 `gis_device_model`。
3. GIS 表单通过 `_shared/options.ts` 暴露的稳定 options 数组渲染 Select。
4. 列表、详情使用 `_shared/render.tsx` 的字典渲染工具把值显示为 label。

## Testing

- 更新 `device-metric-config` schema 测试，断言品牌/型号使用 Select、接入对应 options、列表和详情使用字典渲染。
- 更新 `monitor-device` schema 测试，断言品牌/型号使用 Select，详情使用字典渲染。
- 运行两个聚焦 Vitest 测试。
