# GIS 移除 system 模块直接依赖设计

## 背景

`ruoyi-gis` 当前在 `pom.xml` 中直接依赖 `ruoyi-system`，并在业务代码中直接引用 `org.dromara.system.service` 与 `org.dromara.system.domain`。这会让 GIS 模块越过 api 边界直接耦合 system 的内部 Service、VO 和 Entity，后续 system 内部重构会影响 GIS 编译，也不符合模块分层。

本次调整目标是移除 `ruoyi-gis -> ruoyi-system` 的 Maven 依赖。GIS 如需使用 system 能力，只能依赖 `ruoyi-api` 中稳定暴露的 `org.dromara.system.api` 契约。

## 目标

- 删除 `ruoyi-modules/ruoyi-gis/pom.xml` 中的 `ruoyi-system` 依赖。
- GIS 主代码不再出现 `org.dromara.system.service.*`、`org.dromara.system.domain.*`、`org.dromara.system.domain.vo.*` 等 system 内部包引用。
- 保留现有业务行为：表单编辑锁保存前校验、OSS 上传/下载/删除/扩展信息更新、部门名称补齐、所属园区解析和业务编码生成不降级。
- 将缺失的 system 能力补到 `ruoyi-api` 的窄接口中，由 `ruoyi-system` 现有实现类适配。
- 增加策略测试，后续 GIS 新代码不能重新直接依赖 `ruoyi-system`。

## 非目标

- 不拆分 `ruoyi-system` 模块，也不改 system 的 Controller 路由。
- 不重做 OSS 存储实现、业务编码规则或表单编辑锁完整管理功能。
- 不修改前端接口协议。
- 不把 system 的完整 BO/VO/Entity 移到 `ruoyi-api`，只暴露 GIS 当前需要的 DTO 和窄方法。

## 当前直接耦合点

| 场景 | 当前引用 | 用途 | 处理方向 |
| --- | --- | --- | --- |
| 表单编辑锁 | `ISysFormLockService` | GIS 多个 Controller 在修改前调用 `checkOwned(bizType, bizId)` | 新增 `FormLockService` api 契约，只暴露 `checkOwned` |
| 通用附件上传 | `ISysOssService`、`SysOssVo`、`SysOssExt` | `GisAttachmentServiceImpl` 上传、下载、删除 OSS 对象并写扩展信息 | 扩展 `OssService`，使用 `OssDTO`、`OssExtDTO` |
| 部门基础信息 | `ISysDeptService`、`SysDeptVo` | 关联响应补齐部门名称、导入时向上解析所属园区 | 扩展 `DeptService` 与 `DeptDTO` |
| 业务编码 | `BusinessCodeService` | GIS 编码生成和回收 | 已走 api，保持不变 |
| 运维图片 OSS 绑定 | `OssService`、`OssDTO`、`OssExtDTO` | 查询和更新 OSS 扩展信息 | 已走 api，保持不变 |

## API 契约设计

### 表单锁 API

在 `ruoyi-api` 中新增 `FormLockService`。不扩展现有 `FormLockCleanService`，避免把清理任务语义和业务保存校验语义混在一个接口里。

方法：

```java
void checkOwned(String bizType, String bizId);
```

`ruoyi-system` 的 `ISysFormLockService` 继承该接口，`SysFormLockServiceImpl` 继续复用现有实现。GIS Controller 只注入 `FormLockService`。

### OSS API

扩展 `OssService`，让 GIS 附件服务不再需要 `ISysOssService`：

```java
OssDTO upload(MultipartFile file, OssExtDTO ossExt);

ResponseEntity<byte[]> download(Long ossId);

Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
```

现有 `selectByIds`、`updateExtByIds` 保持不变。`SysOssServiceImpl` 内部在 `SysOssExt` 与 `OssExtDTO` 之间转换，返回 `OssDTO`。GIS 侧只读写 `OssDTO` 和 `OssExtDTO`，不接触 `SysOssVo` 和 `SysOssExt`。

### 部门 API

扩展 `DeptService`：

```java
DeptDTO selectDeptDtoById(Long deptId);

List<DeptDTO> selectDeptDtoByIds(Collection<Long> deptIds);
```

同步扩展 `DeptDTO` 字段：

- `deptCategory`：用于判断是否为园区部门。
- `leader`：保持现有负责人查询能力可复用。

`SysDeptServiceImpl` 将 `SysDeptVo` 转为 `DeptDTO`。方法命名使用 `selectDeptDtoById/selectDeptDtoByIds`，避免和 `ISysDeptService#selectDeptById(Long): SysDeptVo` 发生 Java 返回类型冲突。GIS 的 `GisParkDeptResolver` 使用 `DeptDTO.parentId/deptCategory` 向上查找最近园区部门，`GisRelationResponseAssembler` 使用 `selectDeptDtoByIds` 批量补齐部门名称。

## GIS 改造设计

### Controller 表单锁替换

所有当前注入 `ISysFormLockService` 的 GIS Controller 改为注入 `FormLockService`，调用点保持：

```java
formLockService.checkOwned("gis:enterprise", String.valueOf(bo.getEnterpriseId()));
```

业务类型和校验时机不变。

### 附件服务替换

`GisAttachmentServiceImpl` 改为注入 `OssService`：

- 上传：构造 `OssExtDTO`，调用 `ossService.upload(file, ext)`。
- 下载：调用 `ossService.download(attachment.getOssId())`。
- 删除和失败清理：调用 `ossService.deleteWithValidByIds(ids, true)`。
- 入库字段：从 `OssDTO` 读取 `ossId`、`originalName`、`fileName`、`fileSuffix`、`url`。

扩展字段仍使用公共枚举 `OssExtBizTypeEnum.GIS_ATTACHMENT` 与 `OssExtSourceEnum.GIS`，不写散字符串。

### 部门能力替换

`GisParkDeptResolver` 改为注入 `DeptService`：

- 从 `LoginHelper.getDeptId()` 开始调用 `selectDeptDtoById`。
- 当前部门 `deptCategory=region` 时返回当前部门 ID。
- 否则沿 `parentId` 向上查找，直到找到 `region` 或链路结束。
- 历史异常或空链路按现有业务失败语义处理，不吞掉错误。

`GisRelationResponseAssembler` 改为通过 `DeptService.selectDeptDtoByIds` 批量查询部门名称映射。

## 测试与验收

### 先写失败测试

新增或调整策略测试：

- `ruoyi-gis/pom.xml` 不允许依赖 `ruoyi-system`。
- `ruoyi-gis/src/main/java` 不允许引用 `org.dromara.system.service`、`org.dromara.system.domain`、`org.dromara.system.domain.vo`。
- 表单锁策略测试断言 GIS Controller 字段类型为 `FormLockService`。
- 附件策略测试断言 `GisAttachmentServiceImpl` 使用 `OssService` 与 api DTO。
- 部门相关服务测试改为 mock `DeptService` 和 `DeptDTO`。

这些测试应先在现状下失败，再实施替换。

### 目标回归

优先运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest,GisAttachmentServiceImplTest,GisRelationResponseAssemblerTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest test
```

再运行 GIS 主代码编译：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

最后运行静态扫描：

```bash
rg -n "org\\.dromara\\.system\\.(service|domain)" ruoyi-modules/ruoyi-gis/src/main/java
rg -n "<artifactId>ruoyi-system</artifactId>" ruoyi-modules/ruoyi-gis/pom.xml
git diff --check
```

验收要求：目标测试通过、GIS 编译通过、静态扫描无输出、`git diff --check` 无输出。

## 风险与处理

- `OssService.upload` 会把 Spring Web 类型带入 `ruoyi-api`。当前 `ruoyi-api` 所在父工程已有 Web 相关模块共同编译基础，若编译发现依赖缺口，应在 api 模块补最小必要依赖，不让 GIS 反向依赖 system。
- `DeptDTO` 字段扩展会影响 api 公共对象，但只增加字段，不破坏现有调用方。
- `FormLockService` 命名需要避免与现有 `FormLockCleanService` 混淆；清理任务仍可保留原接口，业务保存校验走新接口。
- system 实现类同时实现内部接口和 api 接口时，需要保持方法异常语义不变，避免 GIS 保存链路错误提示变化。

## 实施清单

- ❌ 新增/调整失败策略测试。
- ❌ 扩展 `ruoyi-api` 的表单锁、OSS、部门契约和 DTO。
- ❌ 调整 `ruoyi-system` 实现类适配 api 契约。
- ❌ 替换 `ruoyi-gis` 主代码和测试中的 system 内部引用。
- ❌ 删除 `ruoyi-gis` 的 `ruoyi-system` Maven 依赖。
- ❌ 运行目标测试、编译和静态扫描。
- ❌ 更新 GIS 复盘文档与技能进度记录。
