# GIS 管网运维记录后端对接 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增管网运维记录后端模块，并让地图弹窗管网“运维记录”页签加载真实接口数据。

**Architecture:** 后端新增 `gis_pipeline_operation_record` 单表模块，挂在 `/gis/pipeline/{pipelineId}` 资源下，复用 RuoYi Plus 标准 Entity/BO/VO/Mapper/Service/Controller 分层。前端新增独立 API 模块，弹窗页签懒加载列表接口，时间范围筛选交给后端执行。测试按 TDD 推进，先写策略/契约测试，再补实现。

**Tech Stack:** Java 21, Spring Boot, MyBatis-Plus, RuoYi Plus, Vue 3, TypeScript, Vitest, antdv-next, alova, pnpm 11。

## Global Constraints

- 后端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis`。
- 前端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`。
- 默认中文 UI 和错误文案。
- 不做通用 `bizType + bizId` 运维记录表。
- 不改企业、排口、标注点等非管网业务的处理记录逻辑。
- 不改通用附件上传、下载、删除流程。
- 不新增复杂工作流、派单、审批或运维状态流转。
- 不在本次实现中构建独立管网运维记录管理页面。
- 列表权限：`gis:pipeline:operationRecord:list`。
- 新增权限：`gis:pipeline:operationRecord:add`。

---

## File Structure

后端 `nanda-gis`：

- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineOperationRecord.java`：管网运维记录实体。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineOperationRecordBo.java`：列表查询和新增请求对象，包含 `params`。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineOperationRecordVo.java`：前端列表响应对象。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineOperationRecordMapper.java`：`BaseMapperPlus` mapper。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineOperationRecordService.java`：服务接口。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java`：列表查询、新增、管网存在校验。
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineOperationRecordController.java`：嵌套在管网资源下的接口。
- Modify `script/sql/gis.sql`：新增表和菜单按钮权限。
- Create `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`：升级脚本。
- Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`：路由、权限、字段、SQL 策略测试。
- Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImplTest.java`：Service 行为单测。

前端 `nanda-gis-web`：

- Create `src/api/gis/pipeline-operation-record/model.d.ts`：VO 和 Query 类型。
- Create `src/api/gis/pipeline-operation-record/index.ts`：列表 API。
- Create `src/api/gis/pipeline-operation-record/__tests__/index.test.ts`：API 源码契约测试。
- Modify `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`：移除模拟数据，接入后端 API。
- Modify `src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`：更新运维页签契约。

---

### Task 1: 后端管网运维记录契约测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImplTest.java`

**Interfaces:**
- Consumes: existing `IGisPipelineService.queryById(Long pipelineId): GisPipelineVo`。
- Produces: failing tests for `GisPipelineOperationRecord*` classes, SQL table, route and service behavior。

- [x] **Step 1: Write the failing policy test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`:

```java
package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisPipelineOperationRecordController;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineOperationRecordService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class GisPipelineOperationRecordPolicyTest {

    @Test
    void controllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisPipelineOperationRecordController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/pipeline");

        Method list = GisPipelineOperationRecordController.class.getDeclaredMethod(
            "list", Long.class, GisPipelineOperationRecordBo.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:pipeline:operationRecord:list");
        assertThat(list.getAnnotation(GetMapping.class).value())
            .containsExactly("/{pipelineId}/operation-records");

        Method add = GisPipelineOperationRecordController.class.getDeclaredMethod(
            "add", Long.class, GisPipelineOperationRecordBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:pipeline:operationRecord:add");
        assertThat(add.getAnnotation(PostMapping.class).value())
            .containsExactly("/{pipelineId}/operation-record");
    }

    @Test
    void modelsExposeRequiredFields() throws Exception {
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("pipelineId").getType()).isEqualTo(Long.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationContent").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("operationUnit").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("principal").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecord.class.getDeclaredField("siteImageOssIds").getType()).isEqualTo(String.class);
        assertThat(GisPipelineOperationRecordBo.class.getDeclaredField("params").getType()).isEqualTo(Map.class);
        assertThat(GisPipelineOperationRecordVo.class.getDeclaredField("operationTime").getType()).isEqualTo(LocalDateTime.class);
    }

    @Test
    void serviceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisPipelineOperationRecordMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
        assertThat(IGisPipelineOperationRecordService.class.getDeclaredMethod("queryListByPipelineId", Long.class, GisPipelineOperationRecordBo.class).getReturnType())
            .isEqualTo(List.class);
        assertThat(IGisPipelineOperationRecordService.class.getDeclaredMethod("insertByBo", GisPipelineOperationRecordBo.class).getReturnType())
            .isEqualTo(Boolean.class);
    }

    @Test
    void sqlDeclaresTableAndMenuPermissions() throws Exception {
        Path root = repositoryRoot();
        String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(root.resolve("script/sql/update/2026-07-14-gis-pipeline-operation-record.sql"));

        assertThat(initSql).contains("create table gis_pipeline_operation_record");
        assertThat(initSql).contains("comment = 'GIS管网运维记录表'");
        assertThat(initSql).contains("operation_content varchar(1000) not null comment '运维内容'");
        assertThat(initSql).contains("gis:pipeline:operationRecord:list");
        assertThat(initSql).contains("gis:pipeline:operationRecord:add");
        assertThat(updateSql).contains("create table if not exists gis_pipeline_operation_record");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:list");
        assertThat(updateSql).contains("gis:pipeline:operationRecord:add");
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
```

- [x] **Step 2: Write the failing service test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImplTest.java`:

```java
package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineOperationRecordServiceImplTest.TestConfig.class)
class GisPipelineOperationRecordServiceImplTest {

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordMapper recordMapper;

    @jakarta.annotation.Resource
    private IGisPipelineService pipelineService;

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(recordMapper, pipelineService);
    }

    @Test
    void insertByBoPersistsRecordWithPipelineIdAndDefaultOperationTime() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenReturn(1);
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationTime(null);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisPipelineOperationRecord> captor = ArgumentCaptor.forClass(GisPipelineOperationRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertThat(captor.getValue().getPipelineId()).isEqualTo(1L);
        assertThat(captor.getValue().getOperationContent()).isEqualTo("清淤巡检");
        assertThat(captor.getValue().getOperationTime()).isNotNull();
    }

    @Test
    void insertByBoRejectsMissingContent() {
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationContent(" ");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("运维内容不能为空");
        verify(recordMapper, never()).insert(any(GisPipelineOperationRecord.class));
    }

    @Test
    void insertByBoRejectsMissingPipeline() {
        when(pipelineService.queryById(1L)).thenReturn(null);
        GisPipelineOperationRecordBo bo = buildBo();

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("管网不存在或无权访问");
    }

    private GisPipelineOperationRecordBo buildBo() {
        GisPipelineOperationRecordBo bo = new GisPipelineOperationRecordBo();
        bo.setPipelineId(1L);
        bo.setOperationTime(LocalDateTime.of(2026, 7, 14, 10, 0));
        bo.setOperationContent("清淤巡检");
        bo.setOperationUnit("运维一队");
        bo.setPrincipal("张三");
        bo.setSiteImageOssIds("1001,1002");
        return bo;
    }

    private GisPipelineVo pipelineVo() {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(1L);
        vo.setPipelineName("雨水管网");
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineOperationRecordMapper recordMapper() {
            return mock(GisPipelineOperationRecordMapper.class);
        }

        @Bean
        IGisPipelineService pipelineService() {
            return mock(IGisPipelineService.class);
        }

        @Bean
        GisPipelineOperationRecordServiceImpl service(GisPipelineOperationRecordMapper recordMapper,
                                                      IGisPipelineService pipelineService) {
            return new GisPipelineOperationRecordServiceImpl(recordMapper, pipelineService);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
```

- [x] **Step 3: Run backend tests and confirm RED**

Run:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
```

Expected: FAIL because `GisPipelineOperationRecord*` classes and SQL script do not exist.

---

### Task 2: 后端模块实现

**Files:**
- Create: backend domain/bo/vo/mapper/service/controller files listed in File Structure
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`

**Interfaces:**
- Consumes: tests from Task 1。
- Produces:
  - `IGisPipelineOperationRecordService.queryListByPipelineId(Long pipelineId, GisPipelineOperationRecordBo bo): List<GisPipelineOperationRecordVo>`
  - `IGisPipelineOperationRecordService.insertByBo(GisPipelineOperationRecordBo bo): Boolean`
  - `GET /gis/pipeline/{pipelineId}/operation-records`
  - `POST /gis/pipeline/{pipelineId}/operation-record`

- [x] **Step 1: Create domain, BO, VO, mapper and service interface**

Implement the backend files following existing GIS style. Important signatures:

```java
public interface IGisPipelineOperationRecordService {
    List<GisPipelineOperationRecordVo> queryListByPipelineId(Long pipelineId, GisPipelineOperationRecordBo bo);
    Boolean insertByBo(GisPipelineOperationRecordBo bo);
}
```

`GisPipelineOperationRecordBo` must include:

```java
private Map<String, Object> params = new HashMap<>();
```

`GisPipelineOperationRecordMapper` must extend:

```java
BaseMapperPlus<GisPipelineOperationRecord, GisPipelineOperationRecordVo>
```

- [x] **Step 2: Implement service**

`GisPipelineOperationRecordServiceImpl` must:

```java
private final GisPipelineOperationRecordMapper recordMapper;
private final IGisPipelineService pipelineService;
```

Required behavior:

- `queryListByPipelineId` calls `ensurePipelineExists(pipelineId)` first.
- Query conditions filter `pipelineId` and `params.beginTime/endTime`.
- Sort by `operationTime desc` and `recordId desc`.
- `insertByBo` rejects null BO, missing pipeline ID, blank operation content.
- `insertByBo` fills `operationTime` with `LocalDateTime.now()` when missing.
- `insertByBo` throws `ServiceException("管网不存在或无权访问")` when `pipelineService.queryById(pipelineId)` returns null.

- [x] **Step 3: Implement controller**

Create `GisPipelineOperationRecordController`:

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/pipeline")
public class GisPipelineOperationRecordController extends BaseController {

    private final IGisPipelineOperationRecordService operationRecordService;

    @SaCheckPermission("gis:pipeline:operationRecord:list")
    @GetMapping("/{pipelineId}/operation-records")
    public R<List<GisPipelineOperationRecordVo>> list(
        @NotNull(message = "管网ID不能为空") @PathVariable Long pipelineId,
        GisPipelineOperationRecordBo bo) {
        return R.ok(operationRecordService.queryListByPipelineId(pipelineId, bo));
    }

    @SaCheckPermission("gis:pipeline:operationRecord:add")
    @Log(title = "GIS管网运维记录", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/{pipelineId}/operation-record")
    public R<Void> add(@NotNull(message = "管网ID不能为空") @PathVariable Long pipelineId,
                       @Validated @RequestBody GisPipelineOperationRecordBo bo) {
        bo.setPipelineId(pipelineId);
        return toAjax(operationRecordService.insertByBo(bo));
    }
}
```

- [x] **Step 4: Add SQL**

In `script/sql/gis.sql`, add table after `gis_pipeline`:

```sql
drop table if exists gis_pipeline_operation_record;
create table gis_pipeline_operation_record
(
    record_id          bigint        not null comment '运维记录ID',
    pipeline_id        bigint        not null comment '管网ID',
    operation_time     datetime      null comment '运维时间',
    operation_content  varchar(1000) not null comment '运维内容',
    operation_unit     varchar(128)  null comment '运维单位',
    principal          varchar(64)   null comment '负责人',
    site_image_oss_ids varchar(500)  null comment '现场图片OSS ID列表',
    remark             varchar(500)  null comment '备注',
    create_dept        bigint        null comment '创建部门',
    create_by          bigint        null comment '创建者',
    create_time        datetime      null comment '创建时间',
    update_by          bigint        null comment '更新者',
    update_time        datetime      null comment '更新时间',
    del_flag           char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (record_id),
    key idx_gis_pipeline_operation_record_pipeline_id (pipeline_id),
    key idx_gis_pipeline_operation_record_time (operation_time)
) comment = 'GIS管网运维记录表';
```

Append menu button rows under the existing管网 button area using unused IDs:

```sql
insert into sys_menu values(1762500000000002056, '运维记录查询', 1762500000000001003, 6, '', '', '', 'N', 'N', 'F', '0', '0', 'gis:pipeline:operationRecord:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000002057, '运维记录新增', 1762500000000001003, 7, '', '', '', 'N', 'N', 'F', '0', '0', 'gis:pipeline:operationRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

Create `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql` with `create table if not exists` and idempotent `delete/insert` menu rows.

- [x] **Step 5: Run backend tests and confirm GREEN**

Run:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
```

Expected: PASS, exit code 0.

---

### Task 3: 前端 API 契约和实现

**Files:**
- Create: `../nanda-gis-web/src/api/gis/pipeline-operation-record/model.d.ts`
- Create: `../nanda-gis-web/src/api/gis/pipeline-operation-record/index.ts`
- Create: `../nanda-gis-web/src/api/gis/pipeline-operation-record/__tests__/index.test.ts`

**Interfaces:**
- Consumes: `GET /gis/pipeline/{pipelineId}/operation-records`。
- Produces:
  - `gisPipelineOperationRecordList(pipelineId: ID, params?: GisPipelineOperationRecordQuery): Promise<GisPipelineOperationRecordVO[]>`
  - `GisPipelineOperationRecordVO`
  - `GisPipelineOperationRecordQuery`

- [x] **Step 1: Write failing frontend API test**

Create `src/api/gis/pipeline-operation-record/__tests__/index.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const apiDir = resolve(import.meta.dirname, '..');

describe('gis pipeline operation record api', () => {
  it('declares nested pipeline operation record list endpoint', () => {
    const source = readFileSync(resolve(apiDir, 'index.ts'), 'utf8');
    const modelSource = readFileSync(resolve(apiDir, 'model.d.ts'), 'utf8');

    expect(source).toContain('gisPipelineOperationRecordList');
    expect(source).toContain('`/gis/pipeline/${pipelineId}/operation-records`');
    expect(source).toContain('alovaInstance.get<GisPipelineOperationRecordVO[]>');
    expect(modelSource).toContain('operationTime?: string');
    expect(modelSource).toContain('operationContent?: string');
    expect(modelSource).toContain('siteImageOssIds?: string');
  });
});
```

- [x] **Step 2: Run frontend API test and confirm RED**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/api/gis/pipeline-operation-record/__tests__/index.test.ts
```

Expected: FAIL because the API module does not exist.

- [x] **Step 3: Implement API module**

Create `model.d.ts`:

```ts
import type { BaseEntity, ID } from '@/api/common';

export interface GisPipelineOperationRecordVO extends BaseEntity {
  operationContent?: string;
  operationTime?: string;
  operationUnit?: string;
  pipelineId?: ID;
  principal?: string;
  recordId?: ID;
  remark?: string;
  siteImageOssIds?: string;
}

export interface GisPipelineOperationRecordQuery {
  params?: {
    beginTime?: string;
    endTime?: string;
  };
}
```

Create `index.ts`:

```ts
import type { ID } from '@/api/common';

import type {
  GisPipelineOperationRecordQuery,
  GisPipelineOperationRecordVO,
} from './model';

import { alovaInstance } from '@/utils/http';

export function gisPipelineOperationRecordList(
  pipelineId: ID,
  params?: GisPipelineOperationRecordQuery,
) {
  return alovaInstance.get<GisPipelineOperationRecordVO[]>(
    `/gis/pipeline/${pipelineId}/operation-records`,
    { params },
  );
}
```

- [x] **Step 4: Run frontend API test and confirm GREEN**

Run:

```bash
pnpm test:unit -- src/api/gis/pipeline-operation-record/__tests__/index.test.ts
```

Expected: PASS, exit code 0.

---

### Task 4: 前端弹窗页签对接

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**
- Consumes: `gisPipelineOperationRecordList` from Task 3。
- Produces: 管网 `history` 页签从后端加载运维记录，不再本地拼装模拟数据。

- [x] **Step 1: Update failing drawer contract test**

Modify `pipeline-ops-drawer.test.ts` first:

```ts
expect(source).toContain('gisPipelineOperationRecordList');
expect(source).toContain('loadPipelineOperationRecords');
expect(source).toContain('pipelineOperationLoading');
expect(source).not.toContain('例行巡检');
expect(source).not.toContain('资料复核');
```

Keep the existing field and `RangePicker` assertions.

- [x] **Step 2: Run drawer test and confirm RED**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: FAIL because the drawer still uses local computed records and does not import `gisPipelineOperationRecordList`.

- [x] **Step 3: Implement drawer API loading**

In `map-popup-detail-drawer.vue`:

1. Import API and type:

```ts
import type { GisPipelineOperationRecordVO } from '@/api/gis/pipeline-operation-record/model';
import { gisPipelineOperationRecordList } from '@/api/gis/pipeline-operation-record';
```

2. Replace local computed simulation with refs:

```ts
const pipelineOperationRecords = ref<GisPipelineOperationRecordVO[]>([]);
const pipelineOperationLoading = ref(false);
```

3. Add loader:

```ts
async function loadPipelineOperationRecords() {
  if (detail.value?.bizType !== 'PIPELINE' || !detail.value.bizId) {
    pipelineOperationRecords.value = [];
    return;
  }
  const range = pipelineOperationTimeRange.value;
  pipelineOperationLoading.value = true;
  try {
    pipelineOperationRecords.value = await gisPipelineOperationRecordList(
      detail.value.bizId,
      range?.length === 2
        ? { params: { beginTime: range[0], endTime: range[1] } }
        : undefined,
    );
  } finally {
    pipelineOperationLoading.value = false;
  }
}
```

4. In `handleTabChange`, when `key === 'history' && detail.value?.bizType === 'PIPELINE'`, call `await loadPipelineOperationRecords()`.

5. In `loadDetail` or `resetState`, clear `pipelineOperationRecords.value = []`.

6. Change reset button:

```vue
<Button
  @click="
    pipelineOperationTimeRange = undefined;
    loadPipelineOperationRecords();
  "
>
  重置
</Button>
```

7. Add `@change="loadPipelineOperationRecords"` to `RangePicker`.

8. Wrap the operation record list with:

```vue
<Spin :spinning="pipelineOperationLoading">
```

9. Change record fields to use `GisPipelineOperationRecordVO`; `recordId` fallback should use `operationTime + operationContent`.

- [x] **Step 4: Run drawer test and confirm GREEN**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS, exit code 0.

---

### Task 5: Focused Verification

**Files:**
- All changed files from Tasks 1-4.

**Interfaces:**
- Consumes: completed backend and frontend implementation。
- Produces: verified cross-repo working state。

- [x] **Step 1: Run backend focused tests**

Run from `nanda-gis`:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
```

Expected: PASS, exit code 0.

- [x] **Step 2: Run frontend focused tests**

Run from `nanda-gis-web`:

```bash
pnpm test:unit -- src/api/gis/pipeline-operation-record/__tests__/index.test.ts src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS, exit code 0.

- [x] **Step 3: Run diff checks in both repos**

Run:

```bash
git diff --check
```

Expected in both `nanda-gis` and `nanda-gis-web`: no output, exit code 0.

- [x] **Step 4: Review final diff**

---

## Completion Status

Completed on 2026-07-14.

- Backend RED was verified before implementation: the focused Maven test failed while `GisPipelineOperationRecord*` production classes and SQL were missing.
- Frontend API RED was verified with `pnpm exec vitest run --dom src/api/gis/pipeline-operation-record/__tests__/index.test.ts`; it failed on missing `index.ts` and `model.d.ts`.
- Drawer RED was verified with `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`; it failed because `gisPipelineOperationRecordList` was not yet used and local mock records still existed.
- Backend GREEN verification:

```bash
bash ./mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
```

Result: PASS, 7 tests run, 0 failures, 0 errors.

- Frontend GREEN verification:

```bash
pnpm exec vitest run --dom src/api/gis/pipeline-operation-record/__tests__/index.test.ts src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Result: PASS, 2 test files, 8 tests.

- Extra type verification:

```bash
pnpm typecheck
pnpm exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 --pretty false
```

Result: blocked by existing unrelated project TypeScript issues. Filtering the typecheck output for `pipeline-operation-record` and `map-popup-detail-drawer` produced no matches.

- Final diff verification:

```bash
git diff --check
```

Result: PASS in both `nanda-gis` and `nanda-gis-web`.

Run:

```bash
git status --short
git diff --stat
```

Expected: only files listed in this plan changed, with no unrelated edits.

---

## 2026-07-16 删除接口与 OSS refId 反写修订计划

**Goal:** 补齐管网运维记录删除后端接口，并将现场图片上传调整为先无 `refId` 上传、保存运维记录后反写 OSS `refId`。

**Architecture:** 删除接口继续挂在 `/gis/pipeline` 控制器下，由 service 校验记录存在后逻辑删除。OSS 反写能力放在系统 OSS 服务中，提供内部 API 与管理端接口；GIS 新增运维记录保存后调用内部 API 批量合并更新 `ext1`，再写入 `gis_attachment`。

**Tech Stack:** Java 25, Spring Boot, MyBatis-Plus, RuoYi Plus, Vue 3, TypeScript, Vitest, antdv-next, pnpm。

### Task A: 后端删除接口测试与实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineOperationRecordController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPipelineOperationRecordService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java`
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`

**Interfaces:**
- Produces: `Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid)`
- Produces: `DELETE /gis/pipeline/operation-record/{recordIds}`

- [ ] Write failing policy and service tests for delete route, permission, SQL permission, missing-record rejection, and successful logical delete.
- [ ] Run focused Maven tests and confirm failure is caused by missing delete implementation.
- [ ] Implement controller/service/interface/SQL changes.
- [ ] Re-run focused Maven tests and confirm pass.

### Task B: OSS ext 反写能力测试与实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/SysOssPolicyTest.java`
- Modify: `ruoyi-api/src/main/java/org/dromara/system/api/OssService.java`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysOssService.java`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysOssController.java`

**Interfaces:**
- Produces: `Boolean updateOssExtByIds(Collection<Long> ids, SysOssExt ossExt)`
- Produces: `Boolean updateExtByIds(Collection<Long> ids, OssExtDTO ossExt)`
- Produces: `PUT /resource/oss/{ossIds}/ext`

- [ ] Write failing policy tests proving the service/controller/API contracts exist and implementation merges `ext1` instead of replacing it blindly.
- [ ] Run focused system OSS test and confirm failure.
- [ ] Implement OSS ext merge/update logic and controller route.
- [ ] Re-run focused system OSS test and confirm pass.

### Task C: 运维图片无 refId 上传与新增后反写

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/pipeline-operation-record-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**
- Consumes: `OssService.updateExtByIds(Collection<Long> ids, OssExtDTO ossExt)`
- Preserves: `gisPipelineOperationRecordAdd(pipelineId, data)` submits `ossIds`

- [ ] Write failing backend tests proving OSS upload metadata may omit `refId`, bound OSS with another `refId` is rejected, and successful insert backfills `refId=recordId`.
- [ ] Write failing frontend test proving upload `ossExt` does not include `refId`.
- [ ] Run backend and frontend focused tests and confirm failure.
- [ ] Implement backend validation/backfill and frontend upload metadata change.
- [ ] Re-run backend and frontend focused tests and confirm pass.

### Task D: 文档、台账和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase*/README.md` if the relevant phase has a pending operation-record entry.
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

- [ ] Record the design change and implementation result.
- [ ] Run backend focused tests: `./mvnw -pl ruoyi-modules/ruoyi-gis,ruoyi-modules/ruoyi-system -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest,SysOssPolicyTest test`
- [ ] Run frontend focused tests: `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts src/api/gis/pipeline-operation-record/__tests__/index.test.ts`
- [ ] Run `git diff --check` in both backend and frontend repositories.
