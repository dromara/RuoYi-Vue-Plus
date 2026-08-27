# 通过排水户获取排口接口设计

## 1. 需求概述

排口管理新增“通过排水户获取排口”的只读查询能力。调用方传入排水户 ID（`enterpriseId`），系统按 `gis_outfall.target_id` 直接关联查询该排水户名下的排口列表，不限制、不校验所属对象类型（`target_type`），也不沿管网做任何拓扑追溯。

本次只新增后端只读接口，不新增数据表、字段、菜单或 SQL 权限；前端如有需要可直接消费该接口。

## 2. 已确认业务口径

- 只按 `gis_outfall.target_id = enterpriseId` 查询，不追加 `target_type` 条件。
- `enterpriseId` 为必填参数，为空由 Controller 参数校验拦截。
- 不校验排水户主表是否存在：直接关联查询语义下，排水户不存在时返回空列表即可。
- 返回完整排口 `GisOutfallVo` 列表，按排口编号、排口 ID 升序，与其他排口查询保持一致。
- 返回的排口列表与其他排口查询响应一致地执行关联对象补全（`GisRelationResponseAssembler.enrichOutfalls`）。
- 无关联排口时返回空数组，不返回 `null`。

## 3. 接口设计

### 3.1 路径与权限

```http
GET /gis/outfall/drainage-user/{enterpriseId}
```

权限复用现有 `gis:outfall:list`，不新增菜单按钮和 SQL 权限。

### 3.2 请求参数

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `enterpriseId` | `Long` | 是 | 排水户 ID，路径参数 |

### 3.3 响应

`R<List<GisOutfallVo>>`，`data` 为该排水户直接关联的排口列表，无关联时为空数组。

## 4. 分层改造边界

### 4.1 Controller

在 `GisOutfallController` 增加 `GET /drainage-user/{enterpriseId}` 方法，负责路径参数绑定、`@NotNull` 校验、权限注解和 `R` 包装，不在 Controller 编排业务逻辑。

### 4.2 Service

`IGisOutfallService` 增加 `listByDrainageUser(Long enterpriseId)`，`GisOutfallServiceImpl` 实现：`enterpriseId` 为空返回空列表，否则调用 Mapper 查询并按现有规则补全关联对象响应。

### 4.3 Mapper

`GisOutfallMapper` 新增 `selectByTargetId(Long targetId)` 默认方法：空 ID 立即返回 `List.of()`；非空时使用 Lambda Wrapper 仅追加 `target_id = targetId` 条件并按排口编号、排口 ID 升序。不追加 `target_type` 条件，与现有 `selectByEnterpriseTarget`（含企业类三种类型过滤）语义区分。

### 4.4 数据库与权限

不新增表和字段，不修改 `gis.sql`；接口复用 `gis:outfall:list`，不新增菜单权限 SQL。

## 5. 异常与边界处理

- `enterpriseId` 为空：Controller `@NotNull` 参数校验异常。
- 排水户不存在或该户无关联排口：返回空列表，不报业务异常。
- 关联排口的 `target_type` 为任意值（含河道等非企业类）：均纳入结果，不做类型过滤。

## 6. 测试设计

新增服务测试和 Mapper/Controller 契约测试，至少覆盖：

1. 按 `targetId` 返回直接关联排口，且不同 `targetType` 的排口均被返回。
2. 无关联排口时返回空列表。
3. `enterpriseId` 为空时返回空列表且不触发 Mapper 查询。
4. Mapper wrapper 契约：SQL 片段包含 `target_id =`、排口编号/ID 升序，且不包含 `target_type` 条件。
5. Mapper 空 ID 不触发查询 SQL。
6. Controller 契约：`GET /gis/outfall/drainage-user/{enterpriseId}`、`gis:outfall:list` 权限、`@PathVariable Long enterpriseId`、返回 `R<List<GisOutfallVo>>`、无 `@PostMapping`。

验收命令使用 JDK25，并显式关闭 Maven 测试跳过：

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false -DskipTests=false \
  -Dtest=GisOutfallByDrainageUserServiceTest,GisOutfallByDrainageUserControllerPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

同时执行 `git diff --check` 和 `ruoyi-gis` 主代码编译。

## 7. 非目标与后续扩展

- 本次不做“排水户 → 下游排口”管网拓扑追溯；如后续需要，应单独设计反向拓扑接口。
- 本次不修改 `selectByEnterpriseTarget`/`countByEnterpriseTarget` 的现有企业类类型过滤语义，新增方法与之并存。
- 本次不新增前端页面；前端如需接入，可消费该专用接口。
