# GIS 集成问题复盘

## 2026-06-15 GIS 用户标注后端闭环

**现象**：用户标注专题最初只有图层和图例配置，地图检索和弹窗无法加载真实标注业务数据；新增标注服务测试后，组合运行还暴露出新增 Mapstruct mapper 未进入所有最小测试上下文时会产生 converter 顺序依赖。

**根因**：用户标注需要主数据、附件关系、处理记录和统一空间要素同步协同落地，不能只依赖专题图层占位；同时 `MapstructUtils` 静态持有 `Converter`，新增 BO/VO 转换器后，任何会初始化该工具的最小 Spring 测试上下文都必须注册完整 mapper 集合。

**解决方案**：新增 `gis_user_marker`、`gis_marker_attachment`、`gis_marker_handle` 三张表及后端维护服务，标注写入后同步 `feature_type=user_annotation` 空间要素，并接入弹窗详情；同步补齐用户标注、附件、处理记录六个 Mapstruct mapper 到相关 GIS 最小测试上下文。

**相关文件**：`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisUserMarkerController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisUserMarkerServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisUserMarkerServiceImplTest.java`

## 2026-06-15 GIS 枚举性质字段约束落地

**现象：** GIS 新增规范要求“所有的类型等带枚举性质的字段都需要创建对应的枚举类，枚举类的注释需要添加中文注释，枚举类的字段注释也需要添加中文注释”。此前 `feature_type`、`layer_category`、`legend_type`、`pool_type`、`available_status`、`outfall_type`、`discharge_type`、`target_type`、`archive_category`、`visible_scope`、`coordinate_system`、`status`、`del_flag`、`visible_flag` 等字段主要以字符串和局部常量表达，服务层还存在 `FEATURE_TYPE_*` 这类硬编码。

**根因：** 早期 GIS 后端优先完成 CRUD、空间要素同步和地图展示接口，枚举性质字段只在 SQL 注释、前端字典和服务局部常量中隐式约束，没有在后端模块形成统一枚举模型；后续新增专题和业务表时容易出现同一编码多处散落、含义不一致的问题。

**解决方案：** 新增 `org.dromara.gis.enums` 包，为 GIS 通用状态、是否标识、删除标志、坐标系、空间要素类型、图层分类、图例类型、应急池类型/可用状态、排口类型/排放类型、归档目标类型/目录类型/可见范围补齐枚举类；每个枚举类、枚举值和 `code/info` 字段均添加中文注释。服务层空间要素同步、地图图层/图例查询、弹窗和应急设施排序改为使用枚举 `getCode()`，并新增 `GisEnumTypePolicyTest` 固化约束。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/*`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`

## 2026-06-15 GIS 专题图配置体系与待接入状态

**现象：** 需求要求雨水管网、污水管网、小区管网、排水户、排口、河道、水利设施、泵站、应急池、监测设备、视频点位、用户标注等专题“层级清晰、权责明确”。如果只保留平铺图层，前端图层面板无法表达排水户下的事业单位/学校/小区/企业、河道水利设施下的闸门、应急池下的企业/公共应急池等层级。

**根因：** 早期 `gis_map_layer` 只覆盖已接入的企业、排口、应急池三个基础图层，缺少 `parent_id`、层级、业务表、接入状态等元数据；同时雨污水管网、河道、泵站、设备、视频等专题还没有客户 Excel 字段或业务表结构，不能贸然创建真实业务表。

**解决方案：** 扩展 `gis_map_layer`，增加父图层、树路径、层级、业务表名和是否已接入业务数据标识；新增 `/gis/map/layer-tree` 返回专题图树。`gis.sql` 初始化需求列出的全部专题和配套图例，已接入业务数据的企业、排口、企业/公共应急池标记为 `implemented_flag=1`，其余专题标记为 `0`，后续业务表完成后再切换。

**相关文件：** `script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayer.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapDisplayService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`

## 2026-06-15 GIS 基础展示后端配置与弹窗聚合

**现象：** GIS 地图展示需要图层、图例、点击弹窗和关联应急设施接口，但一期后端只有统一空间要素查询和企业/排口/应急池/资料归档 CRUD；如果前端直接硬编码图层和图例，后续新增设施类型会要求反复改前端地图配置。

**根因：** 早期一期任务聚焦业务数据维护和空间要素同步，尚未沉淀地图展示元数据；弹窗详情也不能只依赖 `gis_spatial_feature`，因为排口数、应急池数、资料数和设施可用容量来自不同业务表。

**解决方案：** 新增 `gis_map_layer`、`gis_map_legend` 两张配置表和基础种子数据，后端提供 `/gis/map/layers`、`/gis/map/legends` 配置接口；新增 `/gis/popup/{featureType}/{businessId}` 聚合企业、排口、应急池基础信息，新增 `/gis/popup/{featureType}/{businessId}/emergency-facilities` 按可用状态优先、距离升序返回附近应急池。本轮按方案 A 暂不改前端地图组件，不做设备、监测、预警、看板和完整拓扑。

**相关文件：** `script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayer.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLegend.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapDisplayService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`

## 2026-06-15 GIS VO 审计时间 JSON 格式异常

**现象：** GIS 后台管理接口返回的 `createTime`、`updateTime` 为 `2026-06-15T18:05:44.000+08:00` 这类 ISO offset 格式，而前端期望沿用仓库统一的 `yyyy-MM-dd HH:mm:ss` 格式。

**根因：** 公共 `JacksonConfig` 已为 `LocalDateTime` 注册 `yyyy-MM-dd HH:mm:ss` 序列化器，但 GIS 企业、排口、应急池、资料归档 VO 的审计时间字段手工声明为 `java.util.Date`。实体基类 `BaseEntity` 中对应字段实际是 `LocalDateTime`，VO 类型偏差导致响应未走 `LocalDateTime` 的统一格式化规则。

**解决方案：** 将四个 GIS VO 的 `createTime`、`updateTime` 从 `Date` 改为 `LocalDateTime`，不改全局 `Date` 序列化语义，避免影响其他模块历史字段。新增 `GisVoDateTimeTypePolicyTest` 约束 GIS VO 审计时间字段不得继续使用 `java.util.Date`。

**相关文件：** `ruoyi-common/ruoyi-common-json/src/main/java/org/dromara/common/json/config/JacksonConfig.java`、`ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/core/domain/BaseEntity.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseOutfallVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseArchiveVo.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisVoDateTimeTypePolicyTest.java`

## 2026-06-15 GIS 一期前端后台管理接入

**现象：** 前端仓库原先只有 `views/gisControl/home/index.vue`，后端 `script/sql/gis.sql` 的 GIS 菜单却指向 `gis/enterprise/index`、`gis/outfall/index`、`gis/emergencyPool/index`、`gis/archive/index`。按后端一期接口补前端时，API 红灯测试首先报 `#/api/gis/enterprise`、`#/api/gis/outfall`、`#/api/gis/emergencyPool`、`#/api/gis/archive` 模块不存在。前端类型检查还会先被项目既有 `tsconfig` 的 TypeScript 6 `baseUrl` 废弃提示拦截；临时加 `--ignoreDeprecations 6.0` 后，仍会在既有地图、workflow、演示页和公共组件类型处失败。

**根因：** 后端一期已完成企业、排口、应急池、资料归档 CRUD 与空间要素接口，但前端尚未生成对应 API/types 和 Vben V5 页面。菜单组件路径沿用了早期 `gis/...` 设想，而前端真实业务目录是 `views/gisControl`。类型检查失败不是本次 GIS CRUD 页面引入，而是前端仓库已有 TypeScript 6 与 antdv-next 类型适配问题。

**解决方案：** 新增 `apps/web-antd/src/api/gis/{enterprise,outfall,emergencyPool,archive}` API/types，新增 `apps/web-antd/src/views/gisControl/{enterprise,outfall,emergencyPool,archive}` 标准 Vben V5 管理页和抽屉表单；地图相关 API 和三维地图组件暂不改动。将 `script/sql/gis.sql` 中四个菜单组件路径同步改为 `gisControl/.../index`。使用 Vitest 覆盖四个 CRUD API 的后端路由映射，类型检查以“无新增 GIS 文件错误”为当前验收口径，既有类型错误后续单独处理。

**相关文件：** `script/sql/gis.sql`、`apps/web-antd/src/api/gis/__tests__/gis-api.test.ts`、`apps/web-antd/src/api/gis/enterprise/index.ts`、`apps/web-antd/src/api/gis/outfall/index.ts`、`apps/web-antd/src/api/gis/emergencyPool/index.ts`、`apps/web-antd/src/api/gis/archive/index.ts`、`apps/web-antd/src/views/gisControl/enterprise/index.vue`、`apps/web-antd/src/views/gisControl/outfall/index.vue`、`apps/web-antd/src/views/gisControl/emergencyPool/index.vue`、`apps/web-antd/src/views/gisControl/archive/index.vue`

## 2026-06-12 一期最终验证与归档测试上下文顺序依赖

**现象：** 运行 `mvn -pl ruoyi-modules/ruoyi-gis test` 只会触发依赖解析失败；改为 `-am` 后测试能启动，但在 `GisEnterpriseArchiveServiceImplTest` 中报 `cannot find converter from GisEnterpriseArchiveBo to GisEnterpriseArchive`。随后补齐测试上下文后，`ruoyi-admin -am compile` 在沙箱内又因 `~/.msp/incrementMark` 写入权限失败。

**根因：** 第一类是 Maven 命令没有带上 reactor 依赖，内部模块未安装到本地仓库。第二类是 `MapstructUtils` 持有静态 `Converter`，最先加载的最小 Spring 测试上下文没有注册归档映射器，导致后续归档转换顺序依赖。第三类是 Mapstruct Plus 编译期增量缓存写用户目录，沙箱限制会拦截该写入。

**解决方案：** GIS 目标测试统一改为 `-pl ruoyi-modules/ruoyi-gis -am` 并显式关闭 `maven.test.skip`，在 Java 21 环境下执行。将 `GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl` 和 `GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl` 补入三个最先加载的 GIS 测试上下文，消除静态 converter 的测试顺序依赖。`ruoyi-admin -am compile` 改在沙箱外运行，确认 reactor 中包含 `ruoyi-gis` 且构建通过。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureQueryTest.java`

## 2026-06-12 企业管理 CRUD 与空间要素同步

**现象：** 企业服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEnterprise`、`GisEnterpriseBo`、`GisEnterpriseMapper`、`GisEnterpriseServiceImpl` 等符号不存在。补齐生产代码后再次运行，编译失败提示 `com.alibaba.excel.annotation` 包不存在。

**根因：** 第一类失败是预期 RED，企业管理分层尚未实现；第二类失败是项目当前 Excel 依赖已使用 Fesod 包名，VO 注解不能沿用旧 EasyExcel 的 `com.alibaba.excel.annotation`。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现企业编号、统一社会信用代码唯一性校验、删除前关联校验、企业空间要素同步。VO Excel 注解统一使用 `org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated` 和 `org.apache.fesod.sheet.annotation.ExcelProperty`。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-12 企业排口 CRUD 与 Mapstruct 测试上下文

**现象：** 企业排口服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEnterpriseOutfall`、`GisEnterpriseOutfallBo`、`GisEnterpriseOutfallMapper`、`GisEnterpriseOutfallServiceImpl` 等符号不存在。补齐生产代码后，单测单独运行可以通过，但与企业、空间要素服务测试连续运行时会出现 `MapstructUtils` 找不到 converter 或 mapper 的顺序依赖问题。

**根因：** 第一类失败是预期 RED，排口管理分层尚未实现；第二类失败来自 `MapstructUtils` 内部静态持有 `Converter`，多个最小 Spring 测试上下文顺序执行时，后启动的上下文如果只注册本测试用到的 Mapstruct mapper，会覆盖静态 converter，导致其他 GIS 对象转换缺少对应 mapper。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业排口 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现排口编号唯一性校验、所属企业存在校验、排口空间要素同步。所有当前 GIS 服务最小 Spring 测试上下文统一注册企业、排口、空间要素三组 Mapstruct mapper，避免静态 converter 的测试顺序依赖。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseOutfall.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseOutfallBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseOutfallVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseOutfallMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`

## 2026-06-12 应急池 CRUD 与 Mapstruct Plus 编译缓存

**现象：** 应急池服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEmergencyPool`、`GisEmergencyPoolBo`、`GisEmergencyPoolMapper`、`GisEmergencyPoolServiceImpl` 等符号不存在。补齐生产代码后，沙箱内 Maven 编译失败，提示 `java.io.FileNotFoundException: /Users/ahao/.msp/incrementMark (Operation not permitted)`。

**根因：** 第一类失败是预期 RED，应急池管理分层尚未实现；第二类失败来自 Mapstruct Plus 编译期增量缓存会写入用户目录 `~/.msp`，当前工作区沙箱只允许写项目目录和临时目录，因此需要在允许访问用户目录的环境中运行 Maven 验证。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增应急池 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现应急池编号唯一性校验、企业应急池所属企业存在校验、公共应急池无企业新增、应急池空间要素同步。企业删除校验注入 `GisEmergencyPoolMapper` 并纳入应急池关联统计。验证命令在沙箱外运行，确认目标测试和模块编译通过。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`

## 2026-06-12 企业资料归档元数据 CRUD 与版本号规则

**现象：** 企业资料归档服务测试按 TDD 写入后，首次在 `testCompile` 阶段失败，提示 `GisEnterpriseArchive`、`GisEnterpriseArchiveBo`、`GisEnterpriseArchiveMapper`、`GisEnterpriseArchiveServiceImpl` 等符号不存在。补齐生产代码后，沙箱内 Maven 编译再次触发 `java.io.FileNotFoundException: /Users/ahao/.msp/incrementMark (Operation not permitted)`。

**根因：** 第一类失败是预期 RED，归档元数据分层尚未实现；第二类失败仍来自 Mapstruct Plus 编译期增量缓存写入用户目录 `~/.msp`，当前沙箱不允许写该路径。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业资料归档 Entity/BO/VO/Mapper/Service/Controller。归档新增时校验所属企业存在，通过 `GisEnterpriseArchiveMapper.selectLatestVersion(...)` 按企业、关联对象类型、关联对象 ID、资料名称获取最新版本号并自增；删除仅删除归档元数据，不删除 OSS 文件。企业删除校验注入 `GisEnterpriseArchiveMapper` 并纳入归档关联统计。验证命令在沙箱外运行，确认归档服务和企业服务目标测试通过。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseArchive.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseArchiveBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseArchiveVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseArchiveMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseArchiveController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-12 地图要素与全局检索接口

**现象：** 地图要素查询测试按 TDD 写入后，首次在 `testCompile` 阶段失败，提示 `queryMapFeatures`、`globalSearch` 方法不存在。补齐生产代码后，沙箱内 Maven 编译触发 `java.io.FileNotFoundException: /Users/ahao/.msp/incrementMark (Operation not permitted)`；沙箱外运行测试后，`LambdaQueryWrapper#getSqlSegment()` 断言阶段又提示 `can not find lambda cache for this entity [org.dromara.gis.domain.GisSpatialFeature]`。

**根因：** 第一类失败是预期 RED，地图要素查询与全局检索服务接口尚未实现；第二类失败来自 Mapstruct Plus 编译期增量缓存写入用户目录 `~/.msp`；第三类失败来自最小 Spring 单测只 mock mapper，没有启动完整 MyBatis mapper 初始化流程，导致 MyBatis-Plus 没有为 `GisSpatialFeature` 建立 lambda 列缓存。

**解决方案：** 在 `IGisSpatialFeatureService` 与 `GisSpatialFeatureServiceImpl` 新增地图要素查询和全局检索方法。地图要素查询按要素类型、部门、企业、状态过滤并按类型和名称排序；全局检索对空关键词短路返回空列表，非空关键词按名称、编码、地址模糊匹配。新增 `GisMapController` 和 `GisSearchController` 暴露 `/gis/map/features`、`/gis/search/global` 接口。测试中使用 `TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "..."), GisSpatialFeature.class)` 初始化 MP 表元数据；验证命令在沙箱外运行。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisSearchController.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureQueryTest.java`

## 2026-06-12：GIS decimal 类型优化

**现象**

GIS decimal 类型策略测试失败：`ruoyi-gis/src/main/java` 仍存在 `BigDecimal` 类型引用，`script/sql/gis.sql` 仍存在 `decimal` 列定义。批量替换后，策略测试一度继续失败，服务组合测试在沙箱内运行时出现 Mockito inline mock maker 初始化失败。

**根因**

GIS 经纬度、排口管径/高程、应急池容量/液位等字段不属于金额或高精度计算场景，但早期建模沿用了 `decimal` / `BigDecimal`。批量替换时误将 `GisDecimalTypePolicyTest` 的检查关键字从 `BigDecimal` 改为 `Double`，导致测试反向禁止目标类型。服务组合测试依赖 Mockito inline 和 Byte Buddy 动态 agent，自附加 JVM agent 在沙箱内不可用。

**解决方案**

将 GIS 主代码中的非金额小数字段统一改为 `Double`，将 `script/sql/gis.sql` 对应列统一改为 `double`，并把相关单测数据和断言切换为 `Double` 语义。恢复策略测试检查 `BigDecimal`，新增/保留策略测试约束 GIS 主代码不得再引入 `BigDecimal`，GIS SQL 不得再出现 `decimal`。目标服务组合测试需要按权限流程在沙箱外运行。

**相关文件**

- `script/sql/gis.sql`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo`
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDecimalTypePolicyTest.java`
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl`

## 2026-06-15 GIS 弹窗业务数据与拓扑维护

**现象**：弹窗详情中“上下游拓扑”只有标签页，没有真实业务维护表和懒加载接口；新增弹窗配置和拓扑测试后，组合运行一度出现 `MapstructUtils` 找不到新增 converter。

**根因**：基础展示阶段只实现了弹窗聚合和附近应急设施，拓扑边和弹窗配置树属于后续业务维护能力，未在首轮落表。测试失败来自 `MapstructUtils` 静态缓存 `Converter`，最先加载的最小 Spring 测试上下文未注册新增的弹窗配置、拓扑边 Mapstruct mapper。

**解决方案**：新增 `gis_popup_config` 管理弹窗配置树，新增 `gis_topology_edge` 管理显式上下游边；弹窗主详情只返回 lazyUrl，配置树和拓扑详情由独立服务维护和查询。所有会初始化 `MapstructUtils` 的 GIS 最小 Spring 测试上下文同步注册新增 mapper，避免测试顺序依赖。

**相关文件**：`script/sql/gis.sql`、`GisPopupConfigServiceImpl.java`、`GisTopologyEdgeServiceImpl.java`、`GisPopupController.java`、`GisMapDisplayServiceImpl.java`

## 2026-06-16 GIS 一期第 1 步基础主数据

**现象**：本轮按方案 A 新增企业、河道、管网基础主数据时，`ruoyi-gis/src/test/java` 已存在大量后续阶段测试，但 `src/main/java` 只应实现第 1 步范围；若直接运行指定测试，Maven 仍会先编译全部测试源码，导致被范围外类缺失阻塞。

**根因**：仓库测试基线包含地图展示、弹窗、拓扑、用户标注等后续模块用例，而本轮验收目标是企业、河道、管网基础 CRUD；Maven Surefire 的 `-Dtest` 过滤发生在测试编译之后，无法绕开历史测试源码编译。

**解决方案**：本轮严格收敛到第 1 步，新增三张 `gis_` 主数据表和对应后端 CRUD 分层；补齐中文 SQL 注释、枚举、JavaDoc、企业关联删除校验和企业空间要素同步；验收以 `ruoyi-gis` 主代码 `clean compile`、`git diff --check` 和 SQL 规则核查为准，不为通过后续阶段测试而扩大实现范围。

**相关文件**：`script/sql/gis.sql`、`docs/superpowers/plans/2026-06-16-gis-phase1-basic-master-data.md`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
