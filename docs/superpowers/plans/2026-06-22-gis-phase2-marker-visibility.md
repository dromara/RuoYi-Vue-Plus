# GIS 二期第 10 步标注可见范围控制实施计划

> **给 AI 执行者**：按任务逐项执行并维护 checkbox 状态；实现前先遵守 GIS 编码规范、TDD 和完成前验证流程。

**目标：** 建成 GIS 二期第 10 步标注可见范围控制后端能力。

**架构：** 以 `GisMarkerServiceImpl` 作为标注点可见性统一入口，地图服务中直接读取标注点的路径同步复用同一判断口径。继续沿用 RuoYi-Plus 部门数据权限，不新增授权表。

**技术栈：** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、JUnit 5、Mockito。

## 全局约束

- 不修改 `nanda-gis-web` 前端地图、图层、搜索定位、高亮、弹窗或移动端页面代码。
- GIS 后端代码只在 `ruoyi-modules/ruoyi-gis` 内修改。
- 所有新增或调整的 Java 公共 API、字段和方法保持中文 JavaDoc。
- Git 提交信息后面的描述使用中文。

---

### Task 1：标注点服务可见性校验

**文件：**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`

**接口：**
- 消费：`GisMarkerMapper.selectVoById(Long)`、`GisEnterpriseMapper.selectVoList(Wrapper<GisEnterprise>)`
- 产出：`GisMarkerServiceImpl#queryById(Long)` 在当前用户不可见标注点时返回 `null`

- [x] **步骤 1：编写失败测试**

```java
@Test
void queryByIdHidesPrivateMarkerCreatedByOtherUser() {
    GisMarkerVo marker = new GisMarkerVo();
    marker.setMarkerId(1L);
    marker.setMarkerName("他人私有标注");
    marker.setVisibilityScope("PRIVATE");
    marker.setCreateUserId(200L);
    when(markerMapper.selectVoById(1L)).thenReturn(marker);

    GisMarkerVo result = service.queryById(1L);

    assertThat(result).isNull();
}
```

- [x] **步骤 2：运行测试确认失败**

Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerServiceImplTest#queryByIdHidesPrivateMarkerCreatedByOtherUser -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`

实现前预期：失败，因为 `queryById` 会返回他人的私有标注。

- [x] **步骤 3：编写最小实现**

Implement `canAccessMarker` and `appendMarkerVisibility` in `GisMarkerServiceImpl`; use `LoginHelper.getUserId()`、`LoginHelper.getDeptId()` and current-dept enterprise lookup.

- [x] **步骤 4：运行测试确认通过**

Run the same Maven command.

实现后预期：通过，1 个测试通过。

### Task 2：地图标注路径可见性过滤

**文件：**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

**接口：**
- 消费：`GisMarkerVo.visibilityScope`、`GisMarkerVo.createUserId`、`GisMarkerVo.enterpriseId`
- 产出：标注图层数据、标注检索结果和标注要素详情只暴露当前用户可见标注

- [x] **步骤 1：增加地图服务可见性过滤**

在 `GisMapServiceImpl` 的标注图层数据、标注检索和标注详情路径增加可见性校验。

- [x] **步骤 2：保持既有地图标注测试有效**

在 `markerVo(...)` 中将测试标注 `createUserId` 设为 `0L`，匹配无登录测试上下文。

- [x] **步骤 3：运行目标测试**

Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerServiceImplTest,GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`

预期：`GisMarkerServiceImplTest` 9 个测试通过；`GisMapServiceImplTest` 32 个测试通过。

### Task 3：文档、回归和提交

**文件：**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**接口：**
- 消费：Task 2 的目标测试结果
- 产出：GIS 二期第 10 步阶段台账和设计变更记录

- [x] **步骤 1：更新 GIS 设计和阶段台账**

记录 `GIS-CHANGE-0032`，并补充二期任务、决策和验收记录。

- [x] **步骤 2：更新技能进度和复盘**

补充当前进度和四段式复盘条目。

- [x] **步骤 3：运行最终回归**

运行标注点、标注图片、处理记录和地图接口组合回归。

- [x] **步骤 4：提交**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/specs/2026-06-22-gis-phase2-marker-visibility-design.md docs/superpowers/plans/2026-06-22-gis-phase2-marker-visibility.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "实现GIS标注可见范围控制"
```
