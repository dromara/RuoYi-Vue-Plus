# 地图模拟弹窗标注详情增强设计

## 背景

地图模拟弹窗当前已支持标注详情基础信息、现场图片、处理记录和关联信息，但标注分支仍复用后台详情页的通用附件面板和内嵌处理记录表单。用户要求标注详情按地图弹窗场景重新组织：现场图片要像管网运维记录现场图片一样可缩略预览并点击放大；处理记录要弹窗新增并用时间轴展示；关联设施要展示标注周边的管网、排口、节点等要素，并换成卡片风格；操作按钮要收口为编辑、删除、收藏、刷新数据、查看地图定位。

## 目标

- 标注现场图片在地图模拟弹窗中以图片墙展示，点击可放大预览，列表按上传时间倒序。
- 标注处理记录在地图模拟弹窗中以 `Timeline` 时间轴展示，新增入口打开弹窗表单。
- 标注关联设施改为展示周边设施结果，卡片化展示管网、排口、节点等要素。
- 标注操作按钮固定为编辑、删除、收藏/取消收藏、刷新数据、查看地图定位。
- 如果前端所需字段后端缺失，优先扩展既有接口和 VO，不新增标注专用聚合接口。

## 范围

### 包含

- 后端 `ruoyi-gis`：
  - `/gis/map/nearby` 支持把 `PIPELINE` 作为周边候选结果返回。
  - 管网周边距离按管网起点/终点节点到中心点的最近距离计算；缺少有效端点坐标的管网不返回。
  - `GisMarkerProcessRecordVo` 增加 `processUserName`，通过 `processUserId` 翻译得到处理人名称。
- 前端 `nanda-gis-web`：
  - 地图模拟弹窗标注分支加载 `MARKER + markerCode + MARKER_IMAGE` 附件作为现场图片。
  - 新增标注处理记录弹窗，表单参考管网运维记录新增弹窗。
  - 标注处理记录列表改为 `Timeline`，展示处理时间、处理人、前后状态、内容、结果和备注。
  - 标注关联设施使用 `/gis/map/nearby` 结果，按业务类型分组卡片展示。
  - 标注底部操作按钮按用户口径收口。
- 文档和测试：
  - 新增或更新前后端聚焦测试。
  - 更新 GIS 设计变更台账、阶段台账和复盘经验。

### 不包含

- 不新增标注专用 dashboard/聚合接口。
- 不修改真实地图组件、图层绘制、定位动画或地图底座。
- 不新增数据库表、字段或索引。
- 不调整普通后台标注详情页，除非共享 API 类型需要同步字段。
- 不改变通用附件上传和 OSS ext 协议。

## 设计

### 现场图片

地图模拟弹窗标注分支不再直接展示通用附件列表卡片，而是在抽屉内通过 `attachmentList` 查询固定附件：

- `bizType = MARKER`
- `bizId = markerCode`
- `attachmentType = MARKER_IMAGE`

查询结果按 `createTime` 倒序排序；时间为空时按 `attachmentId` 倒序兜底。图片使用 `fileUrl` 作为预览原图，优先使用 `thumbnailUrl || fileUrl` 作为缩略图地址。渲染使用 `antdv-next Image`，缩略图尺寸保持和管网运维现场图片一致的 80px 卡片化风格。上传仍复用 `AttachmentPanel` 的上传弹窗能力或现有通用上传接口，不改变后端附件保存协议。

### 处理记录

新增 `marker-process-record-modal.vue`，接收 `markerId`，使用已有 `markerProcessRecordAdd(markerId, data)` 接口。表单字段：

- 处理后状态：必选，使用 `gisMarkerProcessStatusOptions`。
- 处理时间：可选，后端为空时自动填当前时间。
- 处理结果：可选。
- 处理内容：必填。
- 备注：可选。

抽屉内处理记录列表使用 `Timeline`，数据仍来自 `markerProcessRecordList(markerId)`。时间轴每项展示处理时间，标题展示“处理人 + 前后状态变化”，正文展示处理内容、处理结果和备注。后端 `GisMarkerProcessRecordVo` 增加 `processUserName`，前端无名称时回退 `processUserId`。

### 关联设施

标注的“关联设施”不是业务直接关系，而是周边要素。地图模拟弹窗标注分支打开该页签时调用 `mapPopupNearby`：

- 优先使用标注详情中的 `longitude/latitude` 作为显式中心点。
- 半径沿用地图模拟弹窗当前默认值 500 米。
- 结果按 `/gis/map/nearby` 分组返回，前端卡片展示名称、编号、业务类型、距离、状态、坐标。

后端将 `PIPELINE` 纳入 nearby 支持类型。由于管网为线要素，本次轻量实现只用起终点节点坐标计算管网与中心点的最近距离，不做线段投影或空间索引。返回项仍使用现有 `GisMapNearbyItemVo`，管网可保留 `geometryType=LINE` 和 `geometry`，`longitude/latitude` 为空，前端卡片可正常展示距离和编号。

### 操作按钮

标注分支底部操作按钮只展示：

- 编辑：触发 `openBusinessEdit`，权限 `gis:marker:edit`。
- 删除：触发 `deleteBusiness`，权限 `gis:marker:remove`。
- 收藏/取消收藏：复用地图收藏逻辑，权限 `gis:map:favorite`。
- 刷新数据：重新加载详情和当前懒加载数据。
- 查看地图定位：复用 `handleLocate`，文案改为“查看地图定位”。

其他标注分支不展示“查看业务详情”或“模拟定位”的通用按钮文案。

## 测试

- 后端新增 `GisMapServiceImplTest` 用例：显式中心点查询 `bizTypes=PIPELINE` 时，返回端点坐标在半径内的管网，并按最近端点距离排序；禁用管网默认不返回，`includeDisabled=true` 时返回。
- 后端新增/更新策略测试：`GisMarkerProcessRecordVo` 暴露 `processUserName` 并使用 `USER_ID_TO_NAME` 翻译。
- 前端新增地图模拟弹窗标注测试：断言现场图片从 `attachmentList` 加载、按 `createTime` 排序、使用 `Image` 预览；处理记录使用 `Timeline` 和新增弹窗；关联设施使用 `nearby` 卡片而非通用 relations 表格；底部操作按钮为指定五类。
- 前端运行地图模拟弹窗相关 Vitest 聚焦测试、目录级 ESLint 和相关路径 typecheck 过滤。
- 后端运行 `GisMapServiceImplTest,GisMarkerPolicyTest` 目标测试和 `git diff --check`。

## 风险与约束

- 管网周边距离是端点近似距离，不代表线段到点的精确距离；这是本次轻量实现的明确边界。
- 通用附件 URL 仍只能来自 `fileUrl/thumbnailUrl` 翻译字段，前端不得自行拼接 OSS 地址。
- 地图模拟弹窗首次详情继续使用 `bizType + bizCode`；详情后的编辑、删除、关联和收藏继续使用响应中的 `bizId`。
- 前端全量 typecheck 仍可能受既有非 GIS 基线影响，验收只声明 GIS 相关路径过滤结果。
