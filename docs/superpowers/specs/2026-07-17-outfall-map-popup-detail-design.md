# 地图模拟排口详情弹窗增强设计

## 背景

地图弹窗模拟页已经支持按编码打开排口详情，但当前排口详情仍以通用抽屉占位为主，核心信息、实时监测、历史数据、预警记录、现场图片和操作按钮均未按客户口径完整展示。用户确认本次按“前后端一起改”的方式处理：后端补齐排口弹窗聚合数据和查询过滤，前端渲染排口专属详情面板。

## 范围

本次只修改后台“地图弹窗模拟”中的排口详情弹窗，不修改真实 GIS 一张图地图展示目录，不新增真实设备协议、视频平台或远程控制网关调用。

## 后端设计

- 2026-07-17 按 [GIS-CHANGE-0078](../GIS-DESIGN-CHANGES.md) 修正：不再新增 `GET /gis/map/outfall-dashboard/{outfallId}` 专用接口，排口弹窗聚合字段统一补到 `GET /gis/map/feature-detail` 的 `OUTFALL` 分支。
- `/gis/map/feature-detail` 的 `OUTFALL` summary 返回排口地图详情所需的最新监测读数、历史排放统计、超标次数、预警摘要和当前预警状态。
- 最新监测读数来自 `gis_monitor_data_latest`，按 `targetType=OUTFALL`、`targetId=排口ID` 查询，覆盖流量、液位、COD、氨氮、总磷等已配置或已上报指标。
- 历史统计来自 `gis_monitor_data_history`，默认统计该排口全部历史 `FLOW` 指标数值合计和 `EXCEEDED` 次数。
- 预警摘要来自 `gis_warning_record`，按 `targetType=OUTFALL`、`targetId=排口ID` 查询；未闭环状态为 `PENDING`、`PROCESSING`、`PROCESSED`。
- 修正 `GisWarningRecordServiceImpl` 查询条件，确保预警记录列表支持 `targetType/targetId` 过滤。

## 前端设计

- `popup-config.ts` 更新排口核心字段：排口编号、排口名称、排口类型、所属河道、所属企业/区域、GPS坐标、排放类型、设计排放量、当前实时流量、在线状态、预警状态。
- 排口基础信息页签展示：排口类型、排放去向、接入河道名称、桩号、管径、管底高程、设计排放量、建设时间、运维单位、联系人、联系电话、备注信息。
- 排口实时监测页签从 `feature-detail.summary` 读取核心统计，并调用 `monitor-data/latest/list` 展示指标、当前值、单位、采集时间、状态，超标高亮。
- 排口关联信息页签复用 `/gis/map/relations`，支持点击企业、河道、管网、节点、应急池、监测设备等关联对象打开对应详情；当前没有排口到管网/节点的明确业务字段时，不做坐标或名称猜测。
- 排口上下游拓扑页签复用 `TopologyPanel` 和 `/gis/topology/{bizType}/{bizId}`。
- 排口历史数据页签支持时间范围查询，展示统计卡、历史列表和趋势占位；导出调用排口导出，历史监测数据专用导出接口未明确时不伪造。
- 排口预警记录页签按 `targetType=OUTFALL`、`targetId=排口ID` 查询并展示预警时间、类型、内容、处置状态、处置结果。
- 排口现场图片页签复用通用附件面板，仅展示和上传 `SITE_IMAGE`。
- 排口操作按钮接入编辑、删除、收藏、查看拓扑、导出数据、刷新数据、现场拍照上传、远程控制。现场拍照上传切到现场图片页签；远程控制只给出未配置控制指令的提示，不发送真实控制命令。

## 验收

- 后端目标测试覆盖 `feature-detail` 的 `OUTFALL` summary 聚合统计和预警 `targetType/targetId` 查询过滤，并防止恢复专用 dashboard 接口。
- 前端聚焦测试覆盖排口字段、页签、接口调用、操作按钮和父页面排口编辑/删除/导出接线。
- `git diff --check` 在前后端仓库均无输出。
