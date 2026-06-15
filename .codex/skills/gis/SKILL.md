---
name: nanda-ai-coding
description: nanda-gis AI 编码规范、关键约束等
---


# nanda-gis AI 编码规范

## 关键约束

1. **开发复盘流程**: 每次完成一个功能模块的开发或完成一轮端到端调试后，必须进行复盘：
    - 将遇到的问题、根因分析、解决方案追加到 [GIS-INTEGRATION-PITFALLS.md](./GIS-INTEGRATION-PITFALLS.md)
    - 格式遵循: **现象 → 根因 → 解决方案 → 相关文件** 四段式
    - 更新本文件 (SKILL.md) 的"当前进度"和"已知问题"章节
    - 确保下次会话能从断点无缝继续
2. 开发gis相关的业务时表的前缀为gis_
3. GIS相关需求和开发需要再模块ruoyi-gis中进行
4. 类注释需要添加@author注解-Liu Hao
5. Git提交信息后面的描述尽量使用中文，避免使用英文描述
6. 所有数据库表的注释都需要添加中文注释，所有数据库表的字段注释都需要添加中文注释
7. GIS模块的数据库小数字段除金额或需要高精度计算的字段外，其余应避免使用decimal类型，而应使用float或double类型。
8. 所有的类型等带枚举性质的字段都需要创建对应的枚举类，枚举类命名以Enum结尾，枚举类的注释需要添加中文注释，枚举类的字段注释也需要添加中文注释。
9. 设计文档和计划文档等需要用中文编写。

## 当前进度

- 2026-06-12：GIS 平台一期基础任务 4 已完成。新增企业管理后端 CRUD 分层，新增/修改企业后同步 `feature_type=enterprise` 的统一空间要素；目标测试 `GisEnterpriseServiceImplTest` 3/3 通过，`ruoyi-gis` 模块编译通过。
- 2026-06-12：GIS 平台一期基础任务 5 已完成。新增企业排口后端 CRUD 分层，新增/修改排口后同步 `feature_type=outfall` 的统一空间要素；企业删除校验已纳入排口关联统计；目标测试 `GisEnterpriseOutfallServiceImplTest`、`GisEnterpriseServiceImplTest`、`GisSpatialFeatureServiceImplTest` 8/8 通过，`ruoyi-gis` 模块编译通过。
- 2026-06-12：GIS 平台一期基础任务 6 已完成。新增应急池后端 CRUD 分层，新增/修改应急池后同步 `feature_type=emergency_pool` 的统一空间要素；公共应急池允许无企业归属，企业删除校验已纳入应急池关联统计；当前 GIS 服务测试组合 13/13 通过，`ruoyi-gis` 模块编译通过。
- 2026-06-12：GIS 平台一期基础任务 7 已完成。新增企业资料归档元数据后端 CRUD 分层，新增归档时按企业、关联对象和资料名称自动递增版本号；归档删除仅删除元数据不删除 OSS 文件；企业删除校验已纳入归档关联统计；目标测试 `GisEnterpriseArchiveServiceImplTest`、`GisEnterpriseServiceImplTest` 8/8 通过。
- 2026-06-12：GIS 平台一期基础任务 8 已完成。新增地图要素查询和全局检索后端接口；地图要素查询支持要素类型、部门、企业、状态过滤，全局检索支持要素名称、编码、地址模糊匹配；目标测试 `GisSpatialFeatureQueryTest` 3/3 通过，`ruoyi-gis` 模块编译通过。
- 2026-06-12：GIS 平台一期任务 9 已完成。完成最终验证与开发复盘记录；`ruoyi-gis` 目标测试 20/20 通过，`ruoyi-admin -am compile` 通过，reactor 中已包含 `ruoyi-gis`。
- 2026-06-12：GIS decimal 类型策略已落地。企业、排口、应急池、统一空间要素中的非金额小数字段已由 `BigDecimal` / `decimal` 调整为 `Double` / `double`；新增策略测试覆盖 GIS 主代码不再引入 `BigDecimal`、GIS SQL 不再出现 `decimal`；目标测试组合 22/22 通过。
- 2026-06-15：GIS 一期前端后台管理接入已完成。前端新增企业、排口、应急池、资料归档四套 Vben V5 API/types、列表页和抽屉表单；后端 `gis.sql` 菜单组件路径从 `gis/.../index` 同步为 `gisControl/.../index`；GIS API 路由单测 4/4 通过。
- 2026-06-15：GIS VO 审计时间格式修复已完成。企业、排口、应急池、资料归档 VO 的 `createTime/updateTime` 已从 `Date` 改为 `LocalDateTime`，复用公共 Jackson `yyyy-MM-dd HH:mm:ss` 序列化规则；新增 `GisVoDateTimeTypePolicyTest` 并通过。
- 2026-06-15：GIS 基础展示后端方案 A 已完成。新增图层/图例配置表、实体、VO、Mapper、展示 Service 和 `/gis/map/layers`、`/gis/map/legends` 接口；新增弹窗聚合与关联应急设施接口，支持 `enterprise`、`outfall`、`emergency_pool` 三类要素；目标测试 `GisMapDisplayServiceImplTest` 4/4 通过。
- 2026-06-15：GIS 专题图配置体系已完成。`gis_map_layer` 扩展父图层、树路径、层级、业务表名、接入状态字段；新增 `/gis/map/layer-tree` 返回专题图树；`gis.sql` 初始化需求列出的全部专题和图例，已接入专题通过 `implemented_flag` 标识；目标测试 `GisMapDisplayServiceImplTest` 5/5 通过。
- 2026-06-15：GIS 枚举性质字段约束已落地。新增 `org.dromara.gis.enums` 枚举包，覆盖状态、是否标识、删除标志、坐标系、空间要素类型、图层分类、图例类型、应急池、排口、资料归档等枚举性质字段；服务层空间要素同步和地图展示硬编码改为枚举编码；新增 `GisEnumTypePolicyTest` 并通过。
- 2026-06-15：GIS 弹窗详情业务数据维护已完成。新增弹窗配置树和上下游拓扑边维护能力，弹窗详情接入业务数据配置与拓扑懒加载接口；目标测试 `GisPopupConfigServiceImplTest`、`GisTopologyEdgeServiceImplTest`、`GisMapDisplayServiceImplTest` 通过。
- 2026-06-15：GIS 用户自定义标注后端闭环已完成。新增标注主数据、附件关系、处理记录三套维护能力，标注同步 `feature_type=user_annotation` 的统一空间要素，并接入弹窗详情；目标测试和 `ruoyi-gis` 编译通过。

## 已知问题

- 企业删除关联校验当前已纳入排口、应急池、资料归档关联统计；`GisEnterpriseMapper.countAssociations` 仍是预留扩展点，后续设备、预警等模块完成后需要继续补真实关联统计。
- `MapstructUtils` 静态缓存 `Converter`，GIS 服务测试使用最小 Spring 上下文时需要注册当前 GIS 模块所有 Mapstruct mapper，避免多测试连续运行时出现转换器顺序依赖，尤其是归档转换器。
- Mapstruct Plus 编译期增量缓存会写入 `~/.msp/incrementMark`，沙箱内 Maven 编译可能因用户目录不可写失败；遇到该错误时需要按权限流程在沙箱外运行验证命令。
- GIS 最小 Spring 单测如果要对 `LambdaQueryWrapper#getSqlSegment()` 做断言，需要先通过 `TableInfoHelper.initTableInfo(...)` 初始化目标实体的 MyBatis-Plus 表元数据，否则会报 lambda cache 缺失。
- GIS 新增 `@AutoMapper` BO/VO 后，需要同步补齐所有会初始化 `MapstructUtils` 的最小 Spring 测试上下文中的 mapper bean；`MapstructUtils` 静态缓存 converter，漏补会造成不同测试执行顺序下找不到 converter。
- GIS 服务单测使用 Mockito inline mock maker，沙箱内可能因 Byte Buddy 无法自附加 JVM agent 而加载 Spring 上下文失败；遇到 `Could not initialize inline Byte Buddy mock maker` 时按权限流程在沙箱外运行测试。
- 前端 `@vben/web-antd` 全量 `typecheck` 当前会先被 TypeScript 6 `baseUrl` 废弃提示拦截；临时加 `--ignoreDeprecations 6.0` 后仍存在既有地图、workflow、演示页和公共组件类型错误。GIS 前端改动验收需结合目标 Vitest 和错误列表中是否出现新增 GIS 文件。
- GIS 接口返回给前端的审计时间字段应优先使用 `LocalDateTime`；公共 Jackson 只对 `LocalDateTime` 显式配置了 `yyyy-MM-dd HH:mm:ss` 序列化，VO 手工写成 `Date` 会回到 ISO offset 格式。
- GIS 基础展示方案 A 当前只实现应急池作为关联应急设施来源，弹窗仅预留 `topology` tab，不计算真实上下游拓扑；后续设备、监测、预警、看板和完整拓扑应另起任务补齐。
- 雨水管网、污水管网、小区管网、河道、闸门、泵站、监测设备、视频点位等专题当前只有图层/图例配置，`implemented_flag=0`；必须等客户 Excel 字段或业务口径明确后再建业务表和空间要素同步逻辑。
- 后续新增 GIS 类型、状态、分类、标识、范围、坐标系等带枚举性质字段时，必须先补 `org.dromara.gis.enums` 下对应枚举类或扩展既有枚举，再在业务代码中使用枚举 `getCode()`，避免新增局部硬编码常量。
