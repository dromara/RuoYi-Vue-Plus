# GIS 管网模拟弹窗运维增强设计

## 背景

后台“地图弹窗模拟”页面已经支持管网、排水节点、排水户、排口、实测点和标注点六类要素检索与详情抽屉。管网弹窗当前已有“管网节点、监测汇总、管网拓扑、运维记录、附件资料”等页签配置，但“运维记录”和“管网拓扑”等区域仍以占位提示为主，管网节点表格也只能展示节点信息，不能从节点名称继续打开节点的模拟地图弹窗。

通用附件已改造为 `gis_attachment`，前端和后端目前只支持 `MARKER_IMAGE`、`ENTERPRISE_ATTACHMENT`、`INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` 五类附件。新增“设计图纸、验收报告、运维记录”时必须同步后端枚举、初始化 SQL、升级 SQL 和前端类型，否则上传会被后端附件类型校验拒绝。

## 目标

- 管网模拟弹窗“运维记录”页签展示运维时间、运维内容、运维单位、负责人、现场图片。
- 运维记录支持按时间范围筛选。
- 管网模拟弹窗“附件资料”允许上传和筛选设计图纸、验收报告、运维记录三类新附件。
- 管网弹窗操作按钮区增加并展示：编辑、删除、管网拓扑、收藏、刷新数据、导出数据、地图定位。
- 管网节点列表中的节点名称可点击，并打开该节点的模拟地图弹窗。
- 在不新增运维记录业务表的前提下，优先补齐模拟弹窗展示和交互。

## 非目标

- 不新增管网运维记录后端表、Entity、Mapper、Service 或 Controller。
- 不新增真实 GIS 地图拓扑渲染能力。
- 不重构通用附件表结构。
- 不调整企业、排口、实测点、标注点等非管网弹窗的业务按钮布局。
- 不改变现有管网、管网节点管理页的基础 CRUD 数据结构。

## 方案选择

采用“前端模拟展示优先，附件类型前后端同步”的方案。

管网弹窗的运维记录先由前端根据当前管网详情生成模拟记录，并在前端完成时间过滤。附件类型属于后端校验的一部分，需要同步扩展后端 `GisAttachmentTypeEnum`、附件 BO 注释、初始化 SQL、升级 SQL，以及前端 `GisAttachmentType` 和管网附件配置。

相比完整新增运维记录后端模型，该方案改动更小，符合“模拟弹窗”当前定位；相比纯前端改 UI，该方案能保证新附件类型真实可上传。

## 前端设计

### 管网运维记录页签

在 `nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue` 中增加管网专用运维记录面板。

运维记录字段为：

- 运维时间：`operationTime`。
- 运维内容：`operationContent`。
- 运维单位：`operationUnit`。
- 负责人：`principal`。
- 现场图片：`siteImages`。

数据来源为前端模拟数据：

1. 读取当前管网详情对象中的 `operationUnit`、`contactPerson`、`pipelineName`、`pipelineCode`、`acceptanceDate`、`updateTime`、`createTime` 等字段。
2. 生成少量稳定的模拟记录，运维单位优先使用详情中的 `operationUnit`，负责人优先使用 `contactPerson`，缺失时显示 `-`。
3. 现场图片使用文本占位或空状态，不依赖附件接口反查图片。

时间筛选使用 antdv-next `RangePicker`。筛选字段只影响当前前端模拟记录；未选择范围时展示全部记录。筛选后无记录时显示空状态。

### 监测汇总参考

“运维记录”面板使用当前“监测汇总”页签的表格密度和空状态风格：顶部筛选控件，下面是 antdv-next `Table`，表格 `size="small"`、`bordered`、固定横向滚动宽度。

本次不新增监测汇总接口。现有 `monitoring` 页签可继续使用当前空表或后续单独增强。

### 管网节点名称点击

管网弹窗的 `pipelineNodes` 页签当前使用地图关系接口返回的节点摘要。节点名称列改为可点击的 `action-button` 或 link 样式按钮：

1. 点击节点名称时校验记录 `bizType` 为 `PIPELINE_NODE` 且 `bizId` 存在。
2. 父页面通过独立的子级抽屉 API 设置数据 `{ bizType: 'PIPELINE_NODE', bizId, openedFrom: 'search' }`。
3. 打开第二层模拟地图详情抽屉展示节点信息，不手工指定 `zIndex`，由 Drawer 按实际打开顺序管理叠放；父级管网详情不关闭、不切换详情对象。
4. 关闭节点子级抽屉后，恢复查看原管网详情，父级当前页签、滚动位置和已加载数据保持不变。

若节点缺少 `bizId`，显示 warning，不猜测业务主键。

### 管网操作按钮区

管网类型弹窗底部展示管网专用操作按钮：

- 编辑：触发父页面打开管网编辑弹窗，复用现有 `PipelineModal` 和 `gis:pipeline:edit` 权限。
- 删除：二次确认后调用现有管网删除接口，复用 `gis:pipeline:remove` 权限。
- 管网拓扑：切换到当前抽屉的 `topology` 页签。
- 收藏：复用现有地图收藏能力和 `gis:map:favorite` 权限。
- 刷新数据：复用现有 `loadDetail`。
- 导出数据：调用现有管网导出 API，复用 `gis:pipeline:export` 权限。
- 地图定位：复用现有定位提示逻辑，文案调整为“地图定位”。

非管网类型保持现有通用按钮能力，避免影响其他弹窗。

### 事件边界

`map-popup-detail-drawer.vue` 增加面向父页面的事件：

- `openBusinessEdit`：打开业务编辑弹窗。
- `deleteBusiness`：删除当前业务对象。
- `exportBusiness`：导出当前业务对象或当前业务类型数据。

父页面 `map-popup-simulator/index.vue` 负责连接真实业务弹窗和 API，避免详情抽屉直接挂载所有业务 Modal 或承担页面级删除后的刷新策略。

## 附件类型设计

### 类型编码

新增三类附件类型：

- `DESIGN_DRAWING`：设计图纸。
- `ACCEPTANCE_REPORT`：验收报告。
- `OPERATION_RECORD`：运维记录。

前端 `src/api/gis/attachment/model.d.ts` 的 `GisAttachmentType` 同步扩展。

后端 `GisAttachmentTypeEnum` 同步扩展，并更新 `GisAttachmentBo` 注释。

### 管网附件配置

管网 `PIPELINE` 和管网节点 `PIPELINE_NODE` 的附件允许类型调整为：

- `DESIGN_DRAWING`
- `ACCEPTANCE_REPORT`
- `OPERATION_RECORD`
- `INTERNAL_MATERIAL`
- `EXTERNAL_FILE`
- `OTHER`

默认附件类型调整为 `OPERATION_RECORD`。这样用户在管网模拟弹窗上传附件时默认贴近当前“运维记录”场景，但仍可选择设计图纸和验收报告。

其他业务类型附件配置不变。

### SQL 字典

初始化 SQL 和升级 SQL 中的 `gis_attachment_type` 字典追加三条数据。排序放在现有企业附件之后、内部资料之前，标签分别为“设计图纸”、“验收报告”、“运维记录”。

升级脚本保持幂等删除并重建 `gis_attachment_type` 字典的既有模式。

## 错误与降级处理

- 运维记录模拟数据为空：显示“暂无运维记录”。
- 时间筛选无匹配结果：显示空状态，不清空筛选条件。
- 现场图片为空：显示 `-`。
- 节点记录缺少 `bizId`：提示“当前节点缺少业务ID，无法打开详情”。
- 删除失败：保留抽屉当前状态，由接口错误提示承接。
- 导出失败：由 `useBlobExport` 或请求层错误提示承接。
- 新附件类型字典未返回：前端仍允许通过配置传值，列表展示退回编码文本。

## 权限

- 管网编辑：`gis:pipeline:edit`。
- 管网删除：`gis:pipeline:remove`。
- 管网导出：`gis:pipeline:export`。
- 地图收藏：`gis:map:favorite`。
- 附件查询、上传、下载、删除：继续使用 `gis:attachment:list`、`gis:attachment:upload`、`gis:attachment:download`、`gis:attachment:remove`。

## 测试与验证

前端新增或更新聚焦测试，覆盖：

- `GisAttachmentType` 包含 `DESIGN_DRAWING`、`ACCEPTANCE_REPORT`、`OPERATION_RECORD`。
- 管网和管网节点附件配置包含三类新附件类型，默认类型为 `OPERATION_RECORD`。
- 管网弹窗存在“运维时间、运维内容、运维单位、负责人、现场图片”列定义。
- 管网运维记录存在时间范围筛选控件。
- 管网节点名称列存在点击打开节点模拟弹窗的入口。
- 管网专用操作按钮包含编辑、删除、管网拓扑、收藏、刷新数据、导出数据、地图定位。

后端新增或更新聚焦测试，覆盖：

- `GisAttachmentTypeEnum.isValid` 接受三个新附件类型。
- 初始化 SQL 和升级 SQL 中包含三条新 `gis_attachment_type` 字典数据。

建议验证命令：

```bash
pnpm test:unit -- <前端目标测试文件>
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisAttachmentPolicyTest test
git diff --check
```

若前端或后端全量类型检查仍受既有基线问题影响，应在实现结果中明确说明，并提供本次变更的聚焦验证输出。

## 验收标准

- 管网模拟弹窗能看到运维记录页签，且包含指定五个字段。
- 运维记录可按时间范围筛选，空结果有清晰空状态。
- 管网附件资料可选择设计图纸、验收报告、运维记录并通过后端附件类型校验。
- 管网弹窗底部显示七个指定操作按钮，按钮按权限控制。
- 管网节点列表点击节点名称后打开该节点的模拟地图弹窗。
- 非管网弹窗不因管网专用按钮和运维记录逻辑发生回归。
