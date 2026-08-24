# 排水户管理调整设计

## 目标

将 GIS 的“企业管理”用户界面调整为“排水户管理”，并在现有 `gis_enterprise` 数据模型中增加排水户类型。内部 Java/TS 类名、字段名、API 路径、权限码和业务类型编码保持 `enterprise`，确保现有调用兼容。

## 数据与兼容

- 新增字段 `enterprise_type`，字符串编码如下：
  - `COMPANY`：公司
  - `RESIDENTIAL`：小区
  - `PUBLIC`：公建
- `gis_enterprise` 表结构与升级脚本均设置默认值 `COMPANY`。
- 升级脚本将现有记录中为空的类型回填为 `COMPANY`；完整初始化 SQL 直接使用 `COMPANY` 默认值。
- Entity、BO、VO、前端 API model 同步增加 `enterpriseType`。
- Excel 导入、导出和模板使用“排水户类型”列，并通过 `gis_enterprise_type` 字典转换中文名称与内部编码。

## 用户界面

- 菜单改名为“排水户管理”，按钮、页面标题、查询字段、表格列、详情字段、弹窗标题、导入模板/导出文件和 GeoJSON 导入相关文案统一使用“排水户”口径。
- 新增排水户类型查询项、列表列、表单选择项和详情展示。
- 页面选项复用 GIS 字典懒加载机制，不在页面内硬编码展示映射。
- JavaDoc、日志标题和审计描述改为排水户语义；代码标识符和接口协议保持原样。

## 字典

- 新增字典类型 `gis_enterprise_type`，字典名称为“GIS排水户类型”。
- 初始化 `COMPANY`、`RESIDENTIAL`、`PUBLIC` 三项，默认项为 `COMPANY`。
- 前端 `DictEnum` 与 GIS options 注册该字典。

## 验证

- 后端补充字段、查询条件、导入默认值和 Excel 字典注解的聚焦测试或源码契约测试。
- 前端补充排水户 schema、类型字段和文案契约测试。
- 执行前端相关 Vitest、前端 typecheck（若被既有基线问题阻塞需记录）和后端 `ruoyi-gis` 聚焦 Maven 测试。
