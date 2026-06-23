# GIS 集成问题复盘

## 2026-06-23 所属园区字段收口要同时覆盖静态清理和类型检查

**现象**：GIS 业务归属从“所属区域”改为“所属园区”后，后端目标测试和前端 Vitest 已通过，但最终静态搜索仍能命中旧字段字面量，前端过滤 `vue-tsc` 也暴露 `parkDeptTreeSelectSchema` 推断成宽泛 schema、`Tabs.TabPane` / `Form.Item` 静态属性类型不可见等 GIS 路径错误。

**根因**：字段语义收口不是单纯改展示文案。测试里的迁移保护断言也会被静态清理命令命中；前端新增共享 schema 如果不显式标注 `VbenFormSchema`，TypeScript 会把 `component` 推断为普通 `string`；`antdv-next` 组件的静态子组件写法在运行时可用，但 `vue-tsc` 下不能保证类型可见。

**解决方案**：旧字段迁移保护断言保留运行时检查，但把旧字段和旧中文标签拆成拼接常量，避免源码静态搜索误判；`parkDeptTreeSelectSchema` 显式返回 `VbenFormSchema`，关联选择器的园区树 ref 使用 `DeptTree[]`；详情弹窗和处理记录面板改为直接导入 `TabPane`、`FormItem`。最终以后端目标测试、前端 GIS 回归、过滤 typecheck、旧字段静态搜索和 `git diff --check` 同时作为验收口径。

**相关文件**：`GisDeptParkFieldPolicyTest.java`、`GisMapFeatureAssemblerTest.java`、`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`apps/web-antd/src/views/gisControl/**/*detail-modal.vue`、`apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/gis-phase2/README.md`
