# 监测设备编辑安装位置绑定更新实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**目标：** 修复监测设备编辑时更换安装位置会停用原绑定并新增记录的问题，改为保留原 `bindId` 并直接更新当前绑定记录。

**架构：** 保持现有监测设备新增、编辑接口和事务边界不变，只调整 `GisMonitorDeviceServiceImpl` 的可选绑定同步策略。设备不存在启用绑定时仍新增；存在当前启用绑定时按确定性排序选择当前记录，目标变化则调用不带部门数据权限的 `updateById` 更新原记录。`gis_device_bind` 不具备 `dept_id` 字段，绑定查询和更新不注入园区过滤。

**技术栈：** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ、Maven。

## 全局约束

- GIS 业务修改只在 `ruoyi-modules/ruoyi-gis` 模块内完成。
- 使用 JDK 25 运行 Maven 测试和编译。
- 先写失败测试并确认 RED，再修改生产代码并确认 GREEN。
- 不修改前端、Controller、BO、VO、数据库表结构和 SQL。
- 更新绑定时必须保留原 `bindId`，不得把原记录置为解除状态，不得为同一次编辑新增绑定记录。
- 没有当前启用绑定时仍允许创建新的启用绑定。
- 所有 GIS 开发复盘必须更新 `GIS-INTEGRATION-PITFALLS.md`、`.codex/skills/gis/SKILL.md`、全局设计变更和一期台账。

---

### Task 1：用失败测试固定原绑定更新语义

**状态：✅ 已完成**

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java`

**接口：**

- 消费：`GisMonitorDeviceServiceImpl.updateByBo(GisMonitorDeviceBo)`。
- 约束：`GisDeviceBindMapper.selectEnabledByDeviceId(Long)` 返回的第一条记录是当前绑定。
- 产出：测试 `updateByBoUpdatesExistingBindInsteadOfReplacingIt`，固定保留绑定主键、更新目标且不新增记录的行为。

- [x] **Step 1：把现有替换绑定测试改成更新原绑定测试**

将 `updateByBoReplacesDifferentEnabledBindWhenOptionalBindProvided` 改名为 `updateByBoUpdatesExistingBindInsteadOfReplacingIt`，保留设备和当前绑定准备数据，并将断言调整为：

```java
@Test
void updateByBoUpdatesExistingBindInsteadOfReplacingIt() {
    GisMonitorDeviceBo bo = buildBo();
    bo.setDeviceId(21L);
    bo.setBindTargetType("RIVER");
    bo.setBindTargetId(32L);
    GisDeviceBindVo current = new GisDeviceBindVo();
    current.setBindId(9L);
    current.setDeviceId(21L);
    current.setTargetType("OUTFALL");
    current.setTargetId(31L);
    current.setBindStatus("0");
    when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
    when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
    when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of(current));
    when(deviceBindMapper.updateById(any(GisDeviceBind.class))).thenReturn(1);

    Boolean result = service.updateByBo(bo);

    assertThat(result).isTrue();
    var bindCaptor = forClass(GisDeviceBind.class);
    verify(deviceBindMapper).updateById(bindCaptor.capture());
    GisDeviceBind updated = bindCaptor.getValue();
    assertThat(updated.getBindId()).isEqualTo(9L);
    assertThat(updated.getTargetType()).isEqualTo("RIVER");
    assertThat(updated.getTargetId()).isEqualTo(32L);
    assertThat(updated.getBindStatus()).isEqualTo("0");
    assertThat(updated.getBindTime()).isNotNull();
    assertThat(updated.getUnbindTime()).isNull();
    verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
}
```

- [x] **Step 2：运行聚焦测试并确认 RED**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis \
  -DskipTests=false \
  -Dmaven.test.skip=false \
  -Dtest=GisMonitorDeviceServiceImplTest \
  -Dgroups=dev \
  test
```

预期：测试失败，失败原因是当前实现传给 `updateById` 的实体只包含解除状态和解绑时间，并且仍调用了 `deviceBindMapper.insert`。

- [x] **Step 3：增加编辑时无当前绑定则新增的回归测试**

在同一测试类增加：

```java
@Test
void updateByBoCreatesEnabledBindWhenCurrentBindMissing() {
    GisMonitorDeviceBo bo = buildBo();
    bo.setDeviceId(21L);
    bo.setBindTargetType("RIVER");
    bo.setBindTargetId(32L);
    when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
    when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
    when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of());
    when(deviceBindMapper.insert(any(GisDeviceBind.class))).thenReturn(1);

    Boolean result = service.updateByBo(bo);

    assertThat(result).isTrue();
    var bindCaptor = forClass(GisDeviceBind.class);
    verify(deviceBindMapper).insert(bindCaptor.capture());
    GisDeviceBind inserted = bindCaptor.getValue();
    assertThat(inserted.getDeviceId()).isEqualTo(21L);
    assertThat(inserted.getTargetType()).isEqualTo("RIVER");
    assertThat(inserted.getTargetId()).isEqualTo(32L);
    assertThat(inserted.getBindStatus()).isEqualTo("0");
    assertThat(inserted.getBindTime()).isNotNull();
    verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
}
```

- [x] **Step 4：增加目标未变化时不写绑定的回归测试**

在同一测试类增加：

```java
@Test
void updateByBoKeepsExistingBindWhenTargetUnchanged() {
    GisMonitorDeviceBo bo = buildBo();
    bo.setDeviceId(21L);
    bo.setBindTargetType("OUTFALL");
    bo.setBindTargetId(31L);
    GisDeviceBindVo current = new GisDeviceBindVo();
    current.setBindId(9L);
    current.setDeviceId(21L);
    current.setTargetType("OUTFALL");
    current.setTargetId(31L);
    current.setBindStatus("0");
    when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
    when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
    when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of(current));

    Boolean result = service.updateByBo(bo);

    assertThat(result).isTrue();
    verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
    verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
}
```

---

### Task 2：最小化实现原绑定更新

**状态：✅ 已完成**

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java`

**接口：**

- 消费：`GisDeviceBindMapper.selectEnabledByDeviceId(Long)`。
- 产出：`syncOptionalDeviceBind(Long, GisMonitorDeviceBo)` 采用“无记录则新增、有记录且目标变化则更新第一条当前记录”的语义。

- [x] **Step 1：让启用绑定查询顺序与设备回显一致**

在 `GisDeviceBindMapper.selectEnabledByDeviceId` 的 wrapper 末尾增加：

```java
.orderByDesc(GisDeviceBind::getBindTime)
.orderByDesc(GisDeviceBind::getBindId)
```

完整查询仍只返回启用绑定，不改变公开方法签名。

- [x] **Step 2：修改可选绑定同步逻辑**

将 `syncOptionalDeviceBind` 的核心逻辑替换为：

```java
List<GisDeviceBindVo> enabledBinds = deviceBindMapper.selectEnabledByDeviceId(deviceId);
LocalDateTime now = LocalDateTime.now();
if (enabledBinds.isEmpty()) {
    GisDeviceBind bind = new GisDeviceBind();
    bind.setDeviceId(deviceId);
    bind.setTargetType(bo.getBindTargetType());
    bind.setTargetId(bo.getBindTargetId());
    bind.setBindStatus(GisDeviceBindStatusEnum.ENABLED.getCode());
    bind.setBindTime(now);
    deviceBindMapper.insert(bind);
    return;
}
GisDeviceBindVo current = enabledBinds.getFirst();
if (bo.getBindTargetType().equals(current.getTargetType())
    && bo.getBindTargetId().equals(current.getTargetId())) {
    return;
}
GisDeviceBind update = new GisDeviceBind();
update.setBindId(current.getBindId());
update.setTargetType(bo.getBindTargetType());
update.setTargetId(bo.getBindTargetId());
update.setBindStatus(GisDeviceBindStatusEnum.ENABLED.getCode());
update.setBindTime(now);
deviceBindMapper.updateById(update);
```

删除不再使用的 `unbindDeviceBind(GisDeviceBindVo, LocalDateTime)` 私有方法。不要修改 `updateByBo` 的事务注解和调用顺序。

- [x] **Step 3：运行聚焦测试并确认 GREEN**

运行 Task 1 Step 2 的同一 Maven 命令。

预期：`GisMonitorDeviceServiceImplTest` 全部通过，Maven 输出 `BUILD SUCCESS`，失败数为 0。

- [x] **Step 4：检查实现差异**

运行：

```bash
git diff --check
git diff -- \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java
```

预期：空白检查无输出；差异只包含确定性排序、绑定同步更新和对应测试。

- [x] **Step 5：提交业务修复**

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java
git commit -m "fix(gis): 修复设备安装位置绑定更新逻辑"
```

---

### Task 3：完整验证与 GIS 复盘收口

**状态：✅ 已完成**

**文件：**

- 修改：`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`
- 修改：`docs/superpowers/GIS-DESIGN-CHANGES.md`
- 修改：`docs/superpowers/gis-phase1/README.md`
- 修改：`docs/superpowers/plans/2026-07-24-gis-monitor-device-bind-edit.md`

**接口：**

- 消费：Task 2 已通过的实现和测试结果。
- 产出：可追溯的根因、解决方案、验证命令、提交号和完成状态。

- [x] **Step 1：运行聚焦测试**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis \
  -DskipTests=false \
  -Dmaven.test.skip=false \
  -Dtest=GisMonitorDeviceServiceImplTest,GisDeviceBindServiceImplTest \
  -Dgroups=dev \
  test
```

预期：两个测试类全部通过，失败数为 0。

执行记录：绑定修复首次收口时，完整 `GisMonitorDeviceServiceImplTest` 因生产代码 60 分钟阈值与旧测试 20 分钟断言不一致存在 1 个失败，曾改用绑定相关方法过滤验证。2026-07-24 经用户确认将测试对齐为 59 分钟仍在线、61 分钟离线后，完整运行 `GisMonitorDeviceServiceImplTest,GisDeviceBindServiceImplTest` 共 27 个测试通过、失败数为 0。

- [x] **Step 2：运行主代码编译**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：Reactor 输出 `BUILD SUCCESS`。

- [x] **Step 3：更新 GIS 复盘文档**

在 `GIS-INTEGRATION-PITFALLS.md` 追加四段式记录：

```markdown
## 2026-07-24 监测设备编辑安装位置不应停用原绑定后新增

**现象**：编辑监测设备更换安装位置后，原绑定被置为解除，同时新增一条启用绑定，一次普通编辑产生两条关系记录。

**根因**：`syncOptionalDeviceBind` 把安装位置变更实现为“解除所有启用绑定再新增”，测试也把替换记录作为预期行为，没有约束保留当前绑定主键。

**解决方案**：启用绑定查询按绑定时间和主键倒序确定当前记录；目标变化时直接按原 `bindId` 更新目标类型、目标 ID、启用状态和绑定时间，只有没有当前启用绑定时才新增。测试明确断言不调用新增、不写解除状态。

**相关文件**：`GisMonitorDeviceServiceImpl.java`、`GisDeviceBindMapper.java`、`GisMonitorDeviceServiceImplTest.java`
```

在 `.codex/skills/gis/SKILL.md` 的“当前进度”和“已知问题”补充同一口径，提醒后续不要恢复“停用+新增”。

- [x] **Step 4：更新设计变更和一期台账**

- 将 `GIS-CHANGE-0115` 状态改为 `✅ 已处理`，补充测试数量、编译和差异检查结果。
- 将一期台账“编辑安装位置更新原绑定”状态改为 `✅ 已完成`，回填业务修复提交号和验证记录。
- 将本计划三个 Task 的状态改为 `✅ 已完成`，并勾选全部已执行步骤。

- [x] **Step 5：执行最终静态检查**

运行：

```bash
git diff --check
rg -n "unbindDeviceBind|updateByBoReplacesDifferentEnabledBindWhenOptionalBindProvided" \
  ruoyi-modules/ruoyi-gis/src/main \
  ruoyi-modules/ruoyi-gis/src/test
git status --short
```

预期：`git diff --check` 无输出；旧私有方法和旧测试名扫描无匹配；状态只包含本次复盘文档。

- [x] **Step 6：提交复盘文档**

```bash
git add \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md \
  docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase1/README.md \
  docs/superpowers/plans/2026-07-24-gis-monitor-device-bind-edit.md
git commit -m "docs(gis): 记录设备绑定更新修复复盘"
```
