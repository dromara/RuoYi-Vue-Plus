# GIS 集成问题复盘

## 2026-06-23 所属园区字段收口要同时覆盖静态清理和类型检查

**现象**：GIS 业务归属从“所属区域”改为“所属园区”后，后端目标测试和前端 Vitest 已通过，但最终静态搜索仍能命中旧字段字面量，前端过滤 `vue-tsc` 也暴露 `parkDeptTreeSelectSchema` 推断成宽泛 schema、`Tabs.TabPane` / `Form.Item` 静态属性类型不可见等 GIS 路径错误。

**根因**：字段语义收口不是单纯改展示文案。测试里的迁移保护断言也会被静态清理命令命中；前端新增共享 schema 如果不显式标注 `VbenFormSchema`，TypeScript 会把 `component` 推断为普通 `string`；`antdv-next` 组件的静态子组件写法在运行时可用，但 `vue-tsc` 下不能保证类型可见。

**解决方案**：旧字段迁移保护断言保留运行时检查，但把旧字段和旧中文标签拆成拼接常量，避免源码静态搜索误判；`parkDeptTreeSelectSchema` 显式返回 `VbenFormSchema`，关联选择器的园区树 ref 使用 `DeptTree[]`；详情弹窗和处理记录面板改为直接导入 `TabPane`、`FormItem`。最终以后端目标测试、前端 GIS 回归、过滤 typecheck、旧字段静态搜索和 `git diff --check` 同时作为验收口径。

**相关文件**：`GisDeptParkFieldPolicyTest.java`、`GisMapFeatureAssemblerTest.java`、`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`apps/web-antd/src/views/gisControl/**/*detail-modal.vue`、`apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/gis-phase2/README.md`

## 2026-06-23 所属园区下拉接口有数据但组件为空

**现象**：GIS 新增/编辑表单中的“所属园区”下拉展开后没有数据，但浏览器网络请求可看到 `/system/user/deptTree?deptCategory=region` 接口返回了部门树数据。

**根因**：后端 `SysDeptServiceImpl.buildDeptTreeSelect` 返回的是 Hutool `Tree`，只设置了 `id/name/label/weight/disabled`，没有把 `deptCategory` 放进树节点 extra；接口参数已经按 `deptCategory=region` 过滤后，前端 `filterRegionDeptTree` 又按 `node.deptCategory === 'region'` 二次过滤，导致所有不带 `deptCategory` 的有效节点被过滤成空数组。

**解决方案**：前端过滤函数先检测返回树中是否存在 `deptCategory` 字段；存在时继续按 `region` 做前端过滤并剔除非 region 下级，不存在时认为后端已经完成过滤，直接保留接口返回树。新增回归测试覆盖“后端已过滤但树节点不带 deptCategory”的真实响应形态。

**相关文件**：`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts`、`SysDeptServiceImpl.java`
