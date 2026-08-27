# GIS 设备状态确认超时判定实施计划

**Goal:** 设备状态确认阶段单次遥测值不符合目标时不再立即失败，按动作配置超时时间（如 10s）持续等待，超过超时时间仍未达到目标状态才判定失败。

**Architecture:** 复用 `gis_control_command_outbox.timeout_time`（状态确认阶段已顺延为"状态确认开始时间 + 动作配置超时秒数"）作为超时门槛；`GisDeviceStateConfirmationService.confirm` 对适配器 `REJECTED` 结果做超时判断：未超时继续等待，已超时写 `FAILED`；调度器 `GisMqttCommandOutboxScheduler` 超时兜底（`TIMEOUT`）保持不变。

**Tech Stack:** Java 25、Spring Boot、JUnit 5/Mockito、MyBatis-Plus、MySQL。

## Global Constraints

- 项目使用 JDK 25；后端 Maven 测试必须使用 JDK 25。
- 所有新增 Java 类带 `@author Liu Hao`，公共字段和方法补 JavaDoc。
- GIS 设计变更记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，阶段台账同步。
- 不修改适配器判定语义、不修改调度器、不新增字段/SQL、不修改同步执行契约。
- 不自动向真实设备发送控制指令；测试只使用 mock 单元测试。

## 文件结构

| 文件 | 职责 |
|---|---|
| `GisDeviceStateConfirmationService` | `REJECTED` 未超时继续等待，已超时才写 `FAILED`；新增超时判定 |
| `GisDeviceStateConfirmationServiceTest` | 未超时保持等待、已超时写失败、`waitingOutbox` 补充 `timeoutTime` |

---

### Task 1: TDD 测试先行

**Files:**
- Modify: `GisDeviceStateConfirmationServiceTest`
- Test: `GisDeviceStateConfirmationServiceTest`

- [ ] **Step 1:** 新增"REJECTED 未超时保持等待"测试（不更新 Outbox/指令）
- [ ] **Step 2:** 修改"REJECTED 已超时写失败"测试（原 `rejectedTerminatesOutboxAsFailed` 调整为已超时场景）；`waitingOutbox` 补充 `timeoutTime` 字段
- [ ] **Step 3:** 运行聚焦测试确认新增用例失败（红）

### Task 2: 实现超时门槛

**Files:**
- Modify: `GisDeviceStateConfirmationService`

- [ ] **Step 1:** `confirm` 循环中 `REJECTED` 且未超时 → `continue`（保持 `WAITING_STATE`）
- [ ] **Step 2:** 新增私有方法 `isExpired(outbox)`，以 `timeoutTime` 为基准，null 视为未超时
- [ ] **Step 3:** 运行聚焦测试确认通过（绿）

### Task 3: 回归验证与收尾

- [ ] **Step 1:** 后端 `ruoyi-gis` 聚焦测试全绿（JDK 25）
- [ ] **Step 2:** `git diff --check` 无输出
- [ ] **Step 3:** 更新 `GIS-DESIGN-CHANGES.md` 变更记录、阶段台账与技能"当前进度"（复盘）
