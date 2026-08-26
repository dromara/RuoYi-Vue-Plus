# nanda-gis-web 前端参考

## 项目形态

- 根目录：`nanda-gis-web`。
- 技术栈：Vue 3、TypeScript、Vite 8、pnpm 11、antdv-next、VXE Table、Pinia、Vue Router、alova + axios。
- 常用脚本：`pnpm dev`、`pnpm build`、`pnpm typecheck`、`pnpm lint`、`pnpm test:unit`。
- Node 版本：`^22.18.0 || ^24.0.0`。包管理器：`pnpm@11.2.2`。
- 路径别名：`@/* -> src/*`。
- 依赖版本通过 `pnpm-workspace.yaml` 的 `catalog` 管理；除非项目已有同类写法，不要在 `package.json` 里重复硬编码版本。

## 项目方向

这是从 Vben 5.7 派生并裁剪后的单体前端应用。当前方向是：

- 保留权限、store、router、request、layout、core 基础设施。
- 优先直接使用 `antdv-next`，或使用仓库已有的本地 adapter。
- 表单使用 GIS native form 对 `a-form`/`Form` 的薄封装，不再使用 `useVbenForm`。
- 表格使用原生 `VxeGrid` 和本地工具，不再使用 `useVbenVxeGrid`。
- 不重新引入已移除的重依赖、headless/shadcn 抽象。
- 保护首屏性能。重型 editor/chart/VXE/map 代码应保持路由懒加载或局部隔离。

## 导入规则

- 跨区域导入使用 `@/` 别名；模块内部优先使用相对路径。
- 不要在某个目录内部导入该目录自己的 barrel。ESLint 已禁止类似在 `src/utils/**` 内导入 `@/utils` 的模式；应改用相对路径或具体深层模块。
- 公共 barrel 包括 `src/api/index.ts`、`src/components/index.ts`、`src/stores/index.ts`、`src/utils/index.ts` 等。只能从所属目录外部使用。

## 应用启动

- `src/main.ts` 用 namespace 初始化 preferences，再导入 `bootstrap`。
- `src/bootstrap.ts` 注册全局组件、loading 指令、i18n、Pinia store、权限指令、popup context、router 和样式。
- `src/app.vue` 使用 antdv-next `ConfigProvider` 和 `App` 包裹应用，启用 `--ant-*` CSS 变量，并按 preferences 切换 dark/compact 算法。

## API 与请求规则

- API 模块统一从 `@/utils/http` 导入 `alovaInstance`。
- 后端成功响应采用严格 `{ code, msg, data }`；成功码是 `200`。
- `alovaInstance.get/post/put/delete` 是小写包装方法。需要成功提示的增删改接口使用 `postWithMsg`、`putWithMsg` 或 `deleteWithMsg`。
- token header、语言 header、`ClientID`、查询参数序列化、可选请求加密、响应解密和 401 登出都集中在 `src/utils/http/index.ts`。
- 单个请求需要加密时传 `{ encrypt: true }`，登录接口就是参照。
- 导出通过模块 API 委托 `commonExport`，页面使用 `useBlobExport`。
- 导入使用 `ContentTypeEnum.FORM_DATA`，通常返回未转换的后端导入结果。

## 路由与权限

- 静态 core routes 位于 `src/router/routes`。
- 业务动态路由由后端 `/system/menu/getRouters` 返回。
- `src/router/access.ts` 将后端 `Menu.component` 映射为前端路由组件：
  - `Layout` 和根菜单转为 `BasicLayout`。
  - `ParentView` 转为空组件占位。
  - 带 `meta.link` 的 `InnerLink` 转为 `IFrameView`。
  - 自定义组件转为 `/${menu.component}`，由 `import.meta.glob('../views/**/*.vue')` 解析。
- 按钮和操作使用 `v-access:code="['permission:code']"`。
- 程序内权限判断使用 `useAccess().hasAccessByCodes(...)`。

## GIS 模块目录

GIS 模块成对维护 API 和视图：

```text
src/api/gis/<module>/index.ts
src/api/gis/<module>/model.d.ts
src/views/gisControl/<module>/index.vue
src/views/gisControl/<module>/<module>-search.vue
src/views/gisControl/<module>/<module>-modal.vue
src/views/gisControl/<module>/<module>-detail-modal.vue
src/views/gisControl/<module>/data.tsx
src/views/gisControl/<module>/__tests__/*.test.ts
```

常见参照模块：`river`、`marker`、`pipeline`、`pipeline-node`、`outfall`、`enterprise`、`device-bind`、`topology-edge`。

## GIS API 写法

- model 通常定义 `VO extends BaseEntity`、`Form extends Partial<VO>`、`Query extends PageQuery, Partial<VO>`。
- API 文件定义 `enum Api`，常用键包括 `list`、`root`、`status`，以及可选的 `export`、`import`、`template`。
- 列表返回 `PageResult<VO>`。
- 详情接口使用 `${Api.root}/${id}`。
- 新增/修改使用 `postWithMsg<void>` 和 `putWithMsg<void>`。
- 删除使用 `deleteWithMsg<void>(`${Api.root}/${ids}`)`。
- 状态接口只提交后端需要的 id 和状态/流程字段。
- 导入、导出、模板下载尽量委托 `src/api/gis/common.ts`。

## GIS 列表页写法

- 使用 `<Page :auto-content-height="true">`。
- 表格区域外层使用 antdv-next `Spin`，由本地 `tableLoading` 控制。
- 使用 `<VxeGrid ref="tableRef" v-bind="gridOptions" v-on="gridEvents">`。
- 用 `withDefaultVxeGridOptions<T>` 构建配置。
- 设置 `id: 'gis-<module>-index'`、`rowConfig: { keyField: '<idField>' }`、`height: 'auto'`、`keepSource: true` 和 `toolbarConfig.slots`。
- `proxyConfig.ajax.query` 中合并 `page.currentPage`、`page.pageSize` 和搜索表单值，并按既有页面处理 `PointerEvent`。
- 使用 `useTableQuery(searchFormRef, tableRef, syncCheckedRows?)`，保证 query/reload 不丢失搜索条件。
- 多选页面组合 `getCheckboxRecords()` 和 `getCheckboxReserveRecords()`；批量删除后同时清理当前页和 reserve 选中。
- 操作列使用全局 `ActionButton`，并沿用 antdv-next `Popconfirm`、`Dropdown`、`Space`、`Spin` 等现有写法。

## GIS data.tsx

`data.tsx` 负责 modal schema、columns，必要时也负责 detail fields。

- 搜索区不再使用共享 `GisNativeSearchForm`：各模块本地 `*-search.vue` 直接使用原生 `Form/FormItem` 与控件维护自己的表单模型和时间范围映射。
- 弹窗 schema 通过 `GisNativeForm` 渲染。
- Select 类字段应传 `getPopupContainer` 和 `_shared/options` 中的 options。
- 隐藏 id 字段使用 `dependencies: { show: () => false, triggerFields: [''] }`。
- 必填字段使用 `rules: 'required'`；选择类必填可用 `rules: 'selectRequired'`。
- 跨两列表单项使用 `formItemClass: 'col-span-2 items-start'`。
- 关系字段已有 selector 时使用 `GisRelationSelector` 或模块专用共享 selector，不要退回普通 id 输入框。

## GIS 原生表单

共享文件：

- `src/views/gisControl/_shared/native-form.ts`
- `src/views/gisControl/_shared/native-form.vue`

> `_shared/native-search-form.vue` 已于 2026-08-26 删除（GIS-CHANGE-0173）；搜索区由各模块本地 `*-search.vue` 原生实现。

支持的组件名包括 `Input`、`Textarea`、`InputNumber`、`Select`、`RadioGroup`、`Switch`、`DatePicker`、`RangePicker`、`GisRelationSelector`、`GisParkDeptSelect`、`GisDeviceBindTargetSelector`。

关键行为：

- DatePicker 和 RangePicker 会把后端字符串转成 dayjs 值，并在提交时序列化回格式化字符串。
- `getValues()` 会压缩 `undefined`、`null` 和空字符串。
- `componentProps` 可写成 `(formModel, formApi) => props`。
- `updateSchema` 只合并对象形式的 `componentProps`；不能合并函数形式 props。
- 本地 `*-search.vue` 的时间范围字段自行转换：默认映射 `params.beginTime`/`params.endTime`，看板映射顶层 `beginTime`/`endTime`，空范围删除原字段，日期格式化统一使用 `formatDateTime`。

## GIS 弹窗写法

- 父页面使用 `useVbenModal({ connectedComponent })` 挂载弹窗组件。
- 弹窗组件使用 `destroyOnClose: false`、`fullscreenButton: false`、`onBeforeClose`、`onClosed`、`onConfirm`、`onOpenChange`。
- 使用 `useBeforeCloseDiff` 搭配 `defaultFormValueGetter(formApi)` 做脏数据关闭确认。
- 打开时从 modal data 设置 mode；编辑模式先加载详情；适用时再处理业务编号预览。
- 确认时锁定弹窗、校验、clone values、新增模式清理预览业务编号、调用 add/update API、emit `reload`、关闭弹窗。
- 关闭后重置表单、重置业务编号状态、重置初始化快照。

## 业务编号预览

- 共享工具：`src/views/gisControl/_shared/business-code-preview.ts`。
- 新业务类型加入 `gisBusinessCodePreviewConfigs`。
- 新增模式下，预览会填充并禁用配置的编号字段。
- 新增提交前用 `clearPreviewCodeBeforeSubmit` 清掉预览值，让后端生成真实编号。

## 字典

- 字典常量位于 `src/constants/dict-enum.ts`。
- GIS 字典 options 统一集中在 `src/views/gisControl/_shared/options.ts`。
- `getDictOptions` 内部异步加载，但返回稳定数组引用。不要写依赖同步取值的逻辑，例如 setup 阶段直接读取 `getDictOptions(...)[0]`。
- 表格/详情中的字典展示使用 `_shared/render.tsx`：`formatGisOption`、`renderGisOption`、`renderGisStatus`。

## 关系选择与地图辅助

- 通用关系选择器逻辑位于 `src/views/gisControl/_shared/relation-*`。
- 普通详情页只展示关联设施/周边设施时使用：
  - `src/api/gis/map-helper`
  - `_shared/map-helper-relations-panel.vue`
  - `_shared/map-helper-nearby-panel.vue`
- 不要在普通详情面板中导入完整 GIS 地图页面或 `src/components/map`。已有测试会断言这个边界。
- 真正的 3D 地图页是 `src/views/gisControl/home/index.vue`，它通过 `src/components/map` 使用 Mars3D/Cesium 全局对象。

## VXE 表格注意点

- VXE 全局配置在 `src/components/vxe-table/index.ts` 和 `init.ts`。
- VXE 内置 form 已全局禁用。搜索区使用外部 native search form。
- 全局启用了 `rowConfig.useKey`，用于规避 antdv-next Popconfirm 与 VXE 行在生产环境中的行错配问题。
- 自定义列 storage 默认关闭；除非明确需要且存在 `id`，否则不要打开。
- 页面自己用 antdv-next `Spin` 管 loading 时，`proxyConfig.showLoading` 保持 `false`。

## 样式

- antdv-next token 是颜色来源。优先使用 `--ant-*`、`bg-card` 和既有设计变量。
- 全局 antdv-next 覆盖在 `src/styles/antdv-next/index.css`。
- VXE 主题覆盖在 `src/components/vxe-table/style.css`。
- 后台业务页面保持信息密度和表格优先，不要做营销式 landing page 结构。

## 测试

使用 Vitest。现有 GIS 测试经常通过读取源码来防止结构回退。以下情况要新增或更新测试：

- 修改 `_shared` 共享工具。
- 修改 GIS schema、columns、detail fields 或权限码。
- 修改 native form 行为，尤其是日期/范围日期序列化。
- 修改 map-helper API/面板边界。
- 修改防止旧 adapter 回退的迁移约束。

常用聚焦命令：

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/native-migration.test.ts
pnpm test:unit -- src/views/gisControl/<module>/__tests__/<module>-schema.test.ts
pnpm test:unit -- src/views/gisControl/_shared/__tests__/native-form-date.test.ts
pnpm typecheck
pnpm lint
```

API、model、schema 或公共契约变化时跑 `pnpm typecheck`。只有涉及构建产物、拆包、env 或懒加载时才优先跑 `pnpm build`。
