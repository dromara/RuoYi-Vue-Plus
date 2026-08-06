# GIS 通用附件列表查询对象化设计

## 1. 背景

`GET /gis/attachment/list` 当前以三个平铺请求参数接收查询条件：

```java
public R<List<GisAttachmentVo>> list(
    @NotBlank(message = "业务类型不能为空") @RequestParam String bizType,
    @NotBlank(message = "业务标识不能为空") @RequestParam String bizId,
    @RequestParam(required = false) String attachmentType)
```

`bizType` 和 `bizId` 强制必传，接口只能按单个业务对象查询附件，无法支撑“按业务类型汇总”“按附件类型汇总”“按上传时间段筛选”等场景。同时入参散落在方法签名上，`bizType` 和 `attachmentType` 两个枚举字段没有可选值说明，接口文档无法自解释。

## 2. 目标

- 将 `/gis/attachment/list` 入参收敛为单一查询对象。
- 取消 `bizType`、`bizId`、`attachmentType` 的必传校验，三者均可为空。
- 新增创建时间范围过滤，筛选 `create_time` 落在指定区间内的附件。
- 为 `bizType`、`attachmentType` 两个枚举字段补充可选值及含义的 JavaDoc 说明，使接口文档自解释。
- 同步更新前端 `nanda-gis-web` 的附件查询类型定义。

## 3. 非目标

- 不修改 `upload`、`download`、`remove` 三个附件接口。
- 不修改 `gis_attachment` 表结构，不新增字段或索引。
- 不调整权限标识 `gis:attachment:list`。
- 不修改 `GisAttachmentBo`（写入侧业务对象）。
- 不为列表接口引入分页。
- 不改造附件的数据权限模型（见第 5 节的明确取舍）。

## 4. 方案比较

### 4.1 入参对象：新建查询 BO 还是复用 `GisAttachmentBo`

**方案 A（选定）：新建 `GisAttachmentQueryBo`**

只包含五个查询字段，不带 `@AutoMapper`、`@ExcelProperty`。

优点：

- 查询契约与写入契约分离，字段含义单一。
- 接口文档只暴露真实查询条件。
- 后续增减查询条件不影响附件写入链路。

缺点：模块内多一个类。

**方案 B：复用 `GisAttachmentBo`，在其上追加两个日期字段**

优点：不新增类，改动最小。

缺点：`GisAttachmentBo` 含 `ossId`、`fileSize`、`watermarkText`、`sortOrder`、`status` 等十余个写入侧字段，全部会被 springdoc 当作 query 参数展示，与“入参需要说明可选参数值”的目标相悖；且该类带 `@AutoMapper(target = GisAttachment.class)`，承担实体映射职责，混入查询专用字段会污染映射语义。

### 4.2 日期范围参数形式

**方案 A（选定）：显式字段 `beginCreateTime` / `endCreateTime`**

优点：

- 字段可承载 JavaDoc，被 `therapi-runtime-javadoc` 采集进接口文档。
- 类型为 `LocalDateTime`，绑定期即完成格式校验。
- 与 `GisDashboardQueryBo` 的 `beginTime`/`endTime` 写法同源。

缺点：与 `GisChangeLogBo` 等多数 gis BO 的 `params` Map 写法不一致。

**方案 B：沿用 RuoYi 的 `Map<String, Object> params` 约定**

优点：与模块内多数 BO 一致，前端 `?params[beginTime]=` 传参方式已有先例。

缺点：参数名不出现在类型定义中，无法自文档化，与本次“补充参数说明”的核心目标直接冲突；值为 `Object`，格式错误要到 SQL 执行期才暴露。

## 5. 数据权限取舍

`queryList` 当前第一行即调用 `bizResolver.resolve(bizType, bizId)`。该方法除解析业务上下文外，同时承担**数据权限校验**——它转发到各业务 service 的 `queryList`（带 `@DataPermission`），再经 `firstAccessible` 判定当前用户是否可访问该业务对象，不可访问即抛异常。

`gis_attachment` 表自身没有 `dept_id` 字段，无法直接挂载 `@DataPermission`。因此一旦 `bizType`/`bizId` 变为可选，不传时将失去数据范围过滤。

本次经确认采用的口径：

| 入参组合 | 处理 |
| --- | --- |
| `bizType` 与 `bizId` 均非空 | 调用 `bizResolver.resolve`，业务归属校验与数据权限校验行为与现状完全一致 |
| 仅 `bizType` 非空 | 仅校验枚举合法性，**不做数据权限校验** |
| 仅 `bizId` 非空 | 作为普通等值条件参与查询，**不做数据权限校验** |
| 两者均为空 | 不做业务校验，**不做数据权限校验** |

即：**不带 `bizType` + `bizId` 组合的查询会跨部门返回全量附件。** 该接口受 `gis:attachment:list` 权限保护，此取舍的前提是该权限只授予管理与统计角色。若后续需要向非管理角色开放无 biz 条件的查询，必须另行设计附件侧的数据权限方案（例如为 `gis_attachment` 冗余 `dept_id`，或在查询时按可访问业务对象 ID 集合做 `in` 过滤）。

## 6. 入参定义

新建 `org.dromara.gis.domain.bo.GisAttachmentQueryBo`，实现 `Serializable`，字段如下：

```java
/**
 * 关联业务类型。
 * 可选值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
 * HYDRAULIC_FACILITY=水利设施，PIPELINE=管网，PIPELINE_NODE=管网节点，
 * MONITOR_DEVICE=监测设备，MARKER=用户标注点，OPERATION_RECORD=运维记录。
 * 不传表示不限制业务类型。
 */
private String bizType;

/**
 * 关联业务标识，优先使用业务编码。
 * 需与 bizType 同时传入才会执行业务归属与数据权限校验。
 * 不传表示不限制业务对象。
 */
private String bizId;

/**
 * 附件业务类型。
 * 可选值：MARKER_IMAGE=标注图片，ENTERPRISE_ATTACHMENT=企业附件，
 * DESIGN_DRAWING=设计图纸，ACCEPTANCE_REPORT=验收报告，SITE_IMAGE=现场图片，
 * INTERNAL_MATERIAL=内部资料，EXTERNAL_FILE=对外文件，OTHER=其他附件。
 * 不传表示不限制附件类型。
 */
private String attachmentType;

/**
 * 创建时间范围-开始（含）。格式 yyyy-MM-dd HH:mm:ss。
 */
@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private LocalDateTime beginCreateTime;

/**
 * 创建时间范围-结束（含）。格式 yyyy-MM-dd HH:mm:ss。
 */
@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private LocalDateTime endCreateTime;
```

两处约定需要说明：

**使用 `@DateTimeFormat` 而非 `@JsonFormat`。** `/list` 是 GET 接口，查询参数经 `WebDataBinder` 绑定，不走 Jackson 反序列化，`@JsonFormat` 在此路径上不生效，会导致日期绑定失败。`GisMonitorDataController:107` 已是 `@DateTimeFormat` 写法。

**枚举说明写在字段 JavaDoc，不引入 `@Schema`。** 项目已引入 `therapi-runtime-javadoc`（见根 `pom.xml`），JavaDoc 被采集为 springdoc 文档来源；`ruoyi-gis` 模块全部 BO 均未使用 `@Schema`，`GisAttachmentBo` 与 `GisChangeLogBo` 的枚举字段也都以 JavaDoc 罗列可选值。保持一致。

## 7. 接口与服务契约

Controller 简化为单参数绑定，路由与权限注解不变：

```java
@SaCheckPermission("gis:attachment:list")
@GetMapping("/list")
public R<List<GisAttachmentVo>> list(GisAttachmentQueryBo bo) {
    return R.ok(attachmentService.queryList(bo));
}
```

服务接口签名同步收敛：

```java
List<GisAttachmentVo> queryList(GisAttachmentQueryBo bo);
```

这是一处破坏性签名变更，`IGisAttachmentService.queryList` 当前仅被 `GisAttachmentController` 调用，无其他生产代码调用点。

## 8. 查询实现

`GisAttachmentServiceImpl.queryList` 分两段。

**校验段：**

```java
boolean hasBizType = StringUtils.isNotBlank(bo.getBizType());
boolean hasBizId = StringUtils.isNotBlank(bo.getBizId());
if (hasBizType && hasBizId) {
    bizResolver.resolve(bo.getBizType(), bo.getBizId());
} else if (hasBizType && GisAttachmentBizTypeEnum.fromCode(bo.getBizType()).isEmpty()) {
    throw new ServiceException("附件业务类型不正确");
}
if (StringUtils.isNotBlank(bo.getAttachmentType())
    && !GisAttachmentTypeEnum.isValid(bo.getAttachmentType())) {
    throw new ServiceException("附件类型不正确");
}
```

`bizResolver.resolve` 内部已校验 `bizType` 枚举合法性并在非法时抛出同样的“附件业务类型不正确”，因此两条分支的错误语义一致。

**查询段：**

```java
return attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisAttachment.class)
    .eq(hasBizType, GisAttachment::getBizType, bo.getBizType())
    .eq(hasBizId, GisAttachment::getBizId, bo.getBizId())
    .eq(StringUtils.isNotBlank(bo.getAttachmentType()),
        GisAttachment::getAttachmentType, bo.getAttachmentType())
    .ge(bo.getBeginCreateTime() != null, GisAttachment::getCreateTime, bo.getBeginCreateTime())
    .le(bo.getEndCreateTime() != null, GisAttachment::getCreateTime, bo.getEndCreateTime())
    .orderByAsc(GisAttachment::getSortOrder)
    .orderByAsc(GisAttachment::getAttachmentId));
```

日期条件使用 `ge` / `le` 而非模块内常见的 `between`：`between` 要求两端同时非空才生效，而单边开区间（只给开始或只给结束）是合理用法。上下界均为闭区间，与字段 JavaDoc 描述一致。

`createTime` 定义在 `BaseEntity` 上，`GisAttachment` 继承之，`GisAttachment::getCreateTime` 可直接用于 lambda 条件构造。

排序维持 `sortOrder ASC, attachmentId ASC` 不变。跨业务对象查询时 `sortOrder` 是各业务对象内部序号，全局排序意义有限，但变更排序属于额外的行为变更，不纳入本次范围。

## 9. 影响范围

预计修改：

- 新增 `GisAttachmentQueryBo`。
- `GisAttachmentController`：`list` 方法签名与参数注解。
- `IGisAttachmentService` / `GisAttachmentServiceImpl`：`queryList` 签名与实现。
- `GisAttachmentPolicyTest`：两处反射签名断言。
- `GisAttachmentServiceImplTest`：改造既有用例并新增覆盖。
- `nanda-gis-web` 的 `src/api/gis/attachment/model.d.ts`。

不修改：

- `gis_attachment` 表结构、初始化 SQL、升级 SQL。
- `GisAttachment`、`GisAttachmentVo`、`GisAttachmentBo`。
- `GisAttachmentBizResolver`、`GisAttachmentBizContext`。
- `GisAttachmentMapper`。
- 附件上传、下载、删除接口及其前端调用。
- `attachment-panel.vue` 等前端调用点。

## 10. 前端类型调整

`model.d.ts` 现有定义中 `GisAttachmentUploadParams extends GisAttachmentQuery`。若直接将 `GisAttachmentQuery` 的 `bizId`、`bizType` 放宽为可选，上传参数会连带丢失必传约束——而上传接口后端仍是 `@NotBlank`，类型放宽会使编译期漏掉真实错误。因此解除继承关系，两个接口独立声明：

```ts
export interface GisAttachmentQuery {
  attachmentType?: GisAttachmentType;
  beginCreateTime?: string;
  bizId?: string;
  bizType?: GisAttachmentBizType;
  endCreateTime?: string;
}

export interface GisAttachmentUploadParams {
  attachmentType: GisAttachmentType;
  bizId: string;
  bizType: GisAttachmentBizType;
  remark?: string;
}
```

日期字段类型为 `string`，格式 `yyyy-MM-dd HH:mm:ss`，与后端 `@DateTimeFormat` 对齐。

`attachmentList` 函数签名不变。唯一调用点 `attachment-panel.vue:90` 仍传 `bizType` + `bizId`，无需改动。

## 11. 测试设计

按测试驱动方式先调整测试再改生产实现。

**`GisAttachmentPolicyTest` 必改两处**（签名变更后原断言会抛 `NoSuchMethodException`）：

1. 第 78 行 `getDeclaredMethod("list", String.class, String.class, String.class)` → `getDeclaredMethod("list", GisAttachmentQueryBo.class)`。
2. 第 107 行 `getDeclaredMethod("queryList", String.class, String.class, String.class)` → `getDeclaredMethod("queryList", GisAttachmentQueryBo.class)`。

**`GisAttachmentServiceImplTest`：**

改造 `queryListChecksBusinessAndReturnsAttachments`，改为构造 `GisAttachmentQueryBo` 调用，保留 `verify(bizResolver).resolve("ENTERPRISE", "ENT-001")` 断言（两者均传仍需校验）。

新增用例：

1. 仅传 `bizType`：`verify(bizResolver, never()).resolve(any(), any())`，且不抛异常。
2. 仅传非法 `bizType`：抛 `ServiceException("附件业务类型不正确")`。
3. 传非法 `attachmentType`：抛 `ServiceException("附件类型不正确")`。
4. 传 `beginCreateTime` / `endCreateTime`：日期条件进入查询。
5. 全空入参：不调用 `bizResolver`，正常返回列表。

用例 4 的断言方式需注意：现有测试以 `when(attachmentMapper.selectVoList(any()))` 打桩，`any()` 会吞掉 wrapper 内容，无法验证条件。需改用 `ArgumentCaptor<LambdaQueryWrapper<GisAttachment>>` 捕获 wrapper，断言 `getSqlSegment()` 包含 `create_time`，并用 `getParamNameValuePairs()` 校验绑定的时间值。这与 `GisTopologyEdgePolicyTest:165` 已有的 wrapper 断言写法一致；不使用 `getTargetSql()`，避免因占位符命名变化导致测试脆弱。

## 12. 验收标准

- 不传任何参数调用 `/gis/attachment/list` 返回 200，不再报“业务类型不能为空”。
- 仅传 `bizType=ENTERPRISE` 返回该业务类型下全部附件。
- 传 `beginCreateTime` 与 `endCreateTime` 时，仅返回 `create_time` 落在闭区间内的附件；单边传值时按单边界过滤。
- 同时传 `bizType` 与 `bizId` 时，业务归属校验与数据权限校验行为无回归，越权访问仍被拒绝。
- 非法 `bizType` 或 `attachmentType` 仍返回对应错误提示。
- Swagger 文档中 `bizType`、`attachmentType` 展示完整可选值说明。
- 附件上传、下载、删除接口无回归。
- 前端 `attachment-panel.vue` 附件加载功能无回归，`pnpm typecheck` 通过。
- `ruoyi-gis` 模块编译通过，附件相关测试通过，`git diff --check` 无输出。
