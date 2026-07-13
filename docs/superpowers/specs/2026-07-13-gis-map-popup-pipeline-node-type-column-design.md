# GIS 地图弹窗管网节点类型列调整设计

## 背景

后台“地图弹窗模拟”页面的管网详情包含“管网节点”标签页。该列表当前复用通用关联表格列，第二列为“类型”，展示固定业务类型 `PIPELINE_NODE`，无法表达节点自身的检查井、雨水井、污水井或管网端点类型。

现有 `/gis/map/relations` 接口已在管网节点摘要 `summary` 中返回“节点类型”，因此本次不修改后端和数据库。

## 目标

- 管网弹窗的“管网节点”列表将“类型”列改为“节点类型”。
- 节点类型使用现有 GIS 节点类型字典转换为中文。
- 其他关联列表继续展示通用“类型”列。
- 保留前端工作区中用户尚未提交的标签页文案调整。

## 实现方案

在 `map-popup-detail-drawer.vue` 中保留现有 `relationsColumns`，并新增管网节点专用 `pipelineNodeColumns`。

管网节点列顺序保持现有结构：

1. 名称
2. 节点类型
3. 编号
4. 状态
5. 经度
6. 纬度

“节点类型”列优先读取：

```text
record.summary['节点类型']
```

兼容读取：

```text
record.summary.nodeType
```

取到值后复用现有 `getMapPopupFieldValue` 的 `nodeType` 字典转换逻辑。空值显示 `-`，未知字典值显示原值。

模板仅在 `tab.key === 'pipelineNodes'` 时使用 `pipelineNodeColumns`，其他关系标签页继续使用 `relationsColumns`。不修改关系数据源、接口调用、分页、滚动和空状态逻辑。

## 测试

扩展模拟弹窗抽屉聚焦测试，验证：

- 源码声明 `pipelineNodeColumns`。
- 专用列标题为“节点类型”。
- 专用列读取中文摘要键与 `nodeType` 兼容键。
- `pipelineNodes` 标签页使用专用列。
- 通用关系标签页仍保留 `relationsColumns`。

运行模拟弹窗测试、受影响的 GIS 字典测试、路径类型检查和 `git diff --check`。

## 验收标准

- 管网弹窗的管网节点列表展示实际节点类型中文名称，不再显示固定的 `PIPELINE_NODE`。
- 其他关联列表列定义不变。
- 后端、数据库和真实 GIS 地图无修改。
- 用户当前未提交的 `popup-config.ts`、`map-popup-detail-drawer.vue` 文案调整和 `vite.config.ts` 修改均被保留。
