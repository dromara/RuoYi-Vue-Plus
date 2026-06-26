# GIS 企业选择带出所属园区设计

## 背景

GIS 前端多个表单同时包含“所属企业”和“所属园区”。企业数据本身已经携带 `deptId`，用户在表单中选择企业后，期望所属园区自动同步为该企业的园区，减少重复选择和错填。

## 范围

- 覆盖 `nanda-gis-web` 中使用单选 `GisRelationSelector` 选择企业的 GIS 表单。
- 排口、应急池新增/编辑弹窗选择企业后自动写入 `deptId`。
- 标注点查询表单和新增/编辑弹窗选择企业后自动写入 `deptId`。
- 企业自身隐藏主键字段不处理；排口、应急池查询栏的 `enterpriseIds` 是多选筛选，不自动推导单个园区。

## 方案

新增共享 helper `enterprise-park-fill.ts`，通过 `GisRelationSelector` 的 `change` 回调读取选中企业行对象的 `deptId`，并调用当前 Vben 表单 `formApi.setValues({ deptId })`。当清空选择或企业行缺少 `deptId` 时，不覆盖当前园区值。

表单 schema 中将企业选择器的 `componentProps` 从静态对象调整为 `(formModel, formApi) => props`，在不修改 `GisRelationSelector` 组件协议的前提下拿到当前表单实例。

## 测试

- 共享 helper 单测覆盖有 `deptId` 时填充、清空或缺少 `deptId` 时不覆盖。
- schema 单测覆盖排口、应急池、标注点的企业选择器仍是单选，并且动态 props 绑定自动填园区回调。
