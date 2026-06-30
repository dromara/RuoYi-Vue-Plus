# 全局表单编辑锁设计

## 背景

系统需要在用户修改数据时提供全局互斥能力：当用户 A 正在编辑某条数据时，用户 B 打开同一条数据的编辑表单应被阻止，并提示当前编辑人。锁需要可监控、可清理，管理员可以在管理列表中强制踢出某个编辑用户。被踢用户应收到实时提示并关闭当前编辑页。

本设计采用数据库锁表方案，优先实现通用后端能力，前端先接入 GIS 管理编辑表单，后续其他 CRUD 页面按同一协议逐步接入。

## 目标

- 以业务数据为粒度提供编辑互斥，锁 key 使用 `bizType + bizId` 生成。
- 使用数据库表记录当前编辑锁，支持分页监控、详情查看、管理员强制踢出和过期锁清理。
- 防止死锁：打开编辑时懒清理当前过期锁，后台任务定时清理全部过期锁，管理员可手动清理。
- 被强制踢出的用户通过现有 SSE 消息通道收到指令，前端提示后关闭编辑弹窗或编辑页。
- 保存接口做服务端锁归属校验，防止绕过前端直接调用更新接口。

## 非目标

- 不一次性改造全系统所有表单；首批只接入 GIS 共享编辑弹窗链路。
- 不引入新的实时通信中间件；复用现有 `ruoyi-common-push`、`MessageService`、前端 SSE 监听能力。
- 不做多人协同编辑和字段级合并。

## 数据模型

新增系统表 `sys_form_lock`，放在系统模块管理。核心字段：

- `lock_id`：主键。
- `lock_key`：唯一键，格式如 `gis:enterprise:1001`。
- `biz_type`：业务类型，如 `gis:enterprise`。
- `biz_id`：业务主键字符串，兼容数字和字符串主键。
- `biz_name`：可选业务名称，用于管理列表展示。
- `owner_user_id`、`owner_user_name`、`owner_nick_name`、`owner_dept_id`、`owner_dept_name`：持锁用户信息快照。
- `owner_token`：当前登录 token 或会话标识，用于区分同一用户多端登录。
- `client_key`、`ipaddr`、`browser`、`os`：来源信息，可用于监控列表。
- `status`：当前锁状态，首期只存 `ACTIVE`。管理列表中的“即将过期”“已过期”由 `expire_time` 动态计算。
- `locked_time`：加锁时间。
- `last_heartbeat_time`：最近心跳时间。
- `expire_time`：锁过期时间。
- `create_by`、`create_time`、`update_by`、`update_time`、`remark`：项目标准审计字段。

约束和索引：

- `uk_sys_form_lock_key(lock_key)`：保证同一业务数据只有一把锁。
- `idx_sys_form_lock_owner(owner_user_id)`：按用户查询。
- `idx_sys_form_lock_expire(expire_time)`：清理过期锁。
- `idx_sys_form_lock_biz(biz_type, biz_id)`：业务维度查询。

## 后端接口

普通编辑接口：

- `POST /system/form-lock/acquire`：获取编辑锁。
- `POST /system/form-lock/heartbeat`：续期当前锁。
- `POST /system/form-lock/release`：释放当前锁。
- `POST /system/form-lock/check`：保存前校验锁归属，可由业务更新流程或前端显式调用。

管理接口：

- `GET /system/form-lock/list`：分页查询编辑锁列表，支持业务类型、业务 ID、编辑人、状态、时间范围筛选。
- `GET /system/form-lock/{lockId}`：查看锁详情。
- `DELETE /system/form-lock/{lockId}/kick`：管理员强制踢出。
- `DELETE /system/form-lock/expired`：管理员手动清理过期锁。

权限码：

- `system:form-lock:list`
- `system:form-lock:query`
- `system:form-lock:kick`
- `system:form-lock:clean`

## 锁生命周期

### 获取锁

1. 前端在编辑模式打开表单时调用 `acquire`。
2. 后端先按 `lock_key` 清理当前数据的过期锁。
3. 若无锁，插入 `ACTIVE` 记录并返回成功。
4. 若锁由当前用户当前 token 持有，刷新 `expire_time` 和 `last_heartbeat_time`，允许重入。
5. 若锁由其他用户或其他 token 持有且未过期，返回冲突信息，前端提示“某某正在编辑该数据”，并阻止打开编辑表单。

并发控制使用数据库唯一约束兜底。插入遇到唯一键冲突时，重新查询当前锁；如果已过期则清理后重试，否则按冲突返回。

### 心跳续期

前端打开编辑表单后每 30 秒调用 `heartbeat`，后端只允许 `lock_key + owner_user_id + owner_token` 匹配的持锁会话续期。默认锁有效期建议 2 分钟，即连续心跳失败或浏览器异常关闭后，锁最多约 2 分钟自动失效。

心跳返回锁不存在、已被踢出或归属不匹配时，前端停止心跳，提示用户编辑锁已失效，并关闭当前编辑表单。

### 保存和释放

保存前后端校验锁归属。校验通过后执行业务更新；保存成功后释放锁。保存失败不释放锁，用户可以继续修改并重试。

取消、关闭弹窗、路由离开或组件卸载时调用 `release`。释放接口只允许持锁用户和当前 token 释放自己的锁。被管理员踢出后的前端关闭流程不再发送普通 release，避免误删其他新锁。

### 强制踢出

管理员在管理列表点击“强制踢出”：

1. 后端校验 `system:form-lock:kick` 权限。
2. 查询锁记录并确认仍为 `ACTIVE`。
3. 通过 `@Log` 和操作日志记录管理员、锁信息和踢出原因。
4. 在事务内物理删除该锁，立即释放业务数据，允许其他用户重新获取编辑锁。
5. 通过 `MessageService.publishMessage(List.of(ownerUserId), payload)` 向持锁用户发送 SSE 指令。

推送 payload：

```json
{
  "type": "message",
  "source": "backend",
  "message": "管理员已结束你对该数据的编辑",
  "data": {
    "action": "FORM_LOCK_KICKED",
    "lockKey": "gis:enterprise:1001",
    "bizType": "gis:enterprise",
    "bizId": "1001",
    "reason": "管理员强制释放编辑锁"
  }
}
```

前端收到该指令后：

- 全局通知照常展示。
- 表单锁 composable 匹配 `lockKey`。
- 停止心跳。
- 将本地锁状态标记为 `kicked`。
- 弹出提示。
- 关闭编辑弹窗或编辑页，并清空表单状态。

如果用户 SSE 不在线，下一次心跳或保存校验会发现锁已不存在或归属失效，作为兜底关闭表单。

## 过期锁清理

清理路径分三层：

1. 懒清理：`acquire` 前只清理当前 `lock_key` 的过期锁，保证其他用户不会被死锁挡住。
2. 定时清理：新增 SnailJob 执行器 `formLockCleanJobExecutor`，每 1 分钟执行 `cleanExpiredLocks()`。
3. 手动清理：管理列表提供“清理过期锁”按钮，调用 `DELETE /system/form-lock/expired`。

清理条件：

- `expire_time < now()` 的记录视为过期。
- 清理时只删除过期锁，不处理未过期的活跃锁。
- 清理过程加 `@Lock4j` 或使用条件更新，避免多个节点重复清理造成日志噪声。

应用启动后可执行一次轻量清理，处理异常停机残留。

## 前端接入

新增前端 API 模块 `src/api/system/form-lock`，提供 acquire、heartbeat、release、list、detail、kick、cleanExpired。

新增共享 composable `useFormEditLock`：

- 接收 `bizType`、`bizId`、`bizName`、关闭回调。
- `acquire()` 成功后启动心跳。
- `release()` 负责关闭时释放。
- `stopHeartbeat()` 用于保存成功、关闭或被踢。
- 监听全局 SSE 指令 `FORM_LOCK_KICKED`，匹配当前 `lockKey` 后关闭表单。

扩展现有 `notifyStore`：

- 继续将 SSE 消息转为通知中心消息。
- 同时把原始 payload 分发到一个全局 mitt 事件，例如 `formLockMitt.emit('message', payload)`，供业务 composable 监听。

首批接入 GIS 编辑弹窗：

- `enterprise-modal.vue`
- `river-modal.vue`
- `pipeline-modal.vue`
- `pipeline-node-modal.vue`
- `outfall-modal.vue`
- `emergency-pool-modal.vue`
- `hydraulic-facility-modal.vue`
- `monitor-device-modal.vue`
- `device-bind-modal.vue`
- `marker-modal.vue`

接入方式统一为：编辑模式打开时先 `acquire`，成功后再查询详情；新增模式不加锁。

## 管理列表

新增菜单“表单编辑锁”，建议放在“监控管理”下。页面使用项目现有 VXE 表格和 antdv-next 控件。

列表列：

- 业务类型
- 业务 ID
- 业务名称
- 编辑人
- 部门
- 来源客户端
- IP
- 加锁时间
- 最近心跳时间
- 过期时间
- 状态
- 操作

操作：

- 查看详情：展示锁完整字段和来源信息。
- 强制踢出：二次确认后调用 kick。
- 清理过期锁：工具栏按钮。

## 错误处理

- 获取锁冲突：返回占用人、加锁时间、过期时间，前端展示明确提示。
- 心跳失败：短暂网络错误可重试；连续失败或服务端明确返回锁失效时关闭表单。
- 释放失败：仅记录日志和前端 warning，不阻塞用户关闭页面；过期清理兜底。
- 管理员踢出失败：锁已不存在则提示“锁已释放”，刷新列表。
- 保存接口锁校验失败：返回业务异常，前端提示并关闭编辑表单。

## 测试计划

后端：

- 获取锁成功、冲突、同会话重入、过期锁重抢。
- 心跳续期仅允许持有人。
- release 仅允许持有人。
- 管理员 kick 删除锁并发送推送。
- cleanExpiredLocks 只清理过期锁。
- 保存前锁归属校验。

前端：

- GIS 编辑弹窗 acquire 成功后拉详情。
- acquire 冲突时提示并不打开编辑表单。
- 弹窗关闭和保存成功会释放锁。
- 心跳失效会关闭表单。
- 收到 `FORM_LOCK_KICKED` 且 lockKey 匹配时提示并关闭表单。
- 管理列表查询、详情、踢出、清理按钮行为。

## 实施顺序

1. 后端表结构、领域对象、mapper、service 和锁生命周期单元测试。
2. 后端普通锁接口、管理接口、权限码和 SQL 菜单。
3. SnailJob 清理执行器与手动清理接口。
4. 强制踢出 SSE payload 与后端测试。
5. 前端 form-lock API、SSE 指令分发和 `useFormEditLock`。
6. 接入 GIS 编辑弹窗。
7. 新增表单编辑锁管理页面。
8. 运行后端目标测试、前端单元测试和类型检查。
