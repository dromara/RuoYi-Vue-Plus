# 指标值 SpEL 动态换算实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 FBOX 适配器硬编码的字段 ÷100 改为 `gis_device_metric_config.convert_expr` 配置驱动的统一 SpEL 换算，所有协议通道写入监测数据前统一应用。

**Architecture:** 在 `gis_device_metric_config` 增加 `convert_expr` 列并迁移老 FBOX 配置；新建受限 SpEL 换算服务 `GisMetricValueConvertService`（单值输入，变量 `value`）；在 `GisMonitorDataWriteServiceImpl.write()` 统一调用换算后再做 min/max 校验与落库；管理端保存时校验表达式合法性；前端指标配置页增加表达式字段。

**Tech Stack:** Java 25（JDK azul-25.0.3）、Spring Boot（spring-expression 已随 spring-context 提供）、MyBatis-Plus、Maven 多模块；前端为独立仓库 `nanda-gis-web`：Vue 3 + Vite + antdv-next + Vitest。

## Global Constraints

- 后端测试/编译命令统一为：
  `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=<TestClass> -Dsurefire.failIfNoSpecifiedTests=false test`
- Git 提交信息使用中文，Conventional Commits 格式（`feat(gis): ...` / `refactor(gis): ...` / `feat(gis-web): ...`）。
- 每次任务结束时必须提交，提交前 `git add` 仅包含本任务涉及的文件。
- 迁移 SQL 必须幂等（沿用 `information_schema.columns` 判断模式），主表脚本 `script/sql/gis.sql` 与增量脚本保持同步。
- 换算组件只允许单值输入（变量 `value`），禁止多字段/整包上下文。
- SpEL 上下文必须限制：禁 `T()` 类型引用、`new` 构造、`@bean` 引用，方法调用走白名单。
- 前端修改在 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web` 仓库内进行，遵循该仓库原生表单/VXE 约定，不做回退封装。
- 前端验证命令：`pnpm test:unit -- <test-file>`；涉及公共类型契约时运行 `pnpm typecheck`。
- 设计文档：[2026-08-26-gis-metric-value-convert-expression-design.md](../specs/2026-08-26-gis-metric-value-convert-expression-design.md)

---

### Task 1: 指标配置新增 convert_expr 字段与迁移 SQL

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceMetricConfig.java:60-70`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceMetricConfigBo.java:48-58`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceMetricConfigVo.java:32-42`
- Modify: `script/sql/gis.sql:488-515`
- Create: `script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**Interfaces:**
- Consumes: 无。
- Produces: `GisDeviceMetricConfigVo.getConvertExpr()/setConvertExpr()`、`GisDeviceMetricConfigBo.getConvertExpr()/setConvertExpr()`、`GisDeviceMetricConfig.getConvertExpr()/setConvertExpr()`，均为 `String`；增量 SQL 文件名 `script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql`。

- [ ] **Step 1: 在 SQL 策略测试中新增失败测试**

在 `GisPhase3SqlPolicyTest` 新增测试方法（放在 `microWaterQualityDeviceTypeIsDefinedInAllSqlScripts` 之后）：

```java
/**
 * 校验指标换算表达式字段同步到全量SQL和增量SQL，并回填老FBOX配置。
 *
 * @throws Exception 读取SQL失败时抛出
 */
@Test
void metricConvertExprIsDefinedInAllSqlScripts() throws Exception {
    String gisSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
    String updateSql = Files.readString(repositoryRoot().resolve(
        "script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql"));

    assertThat(gisSql).contains("convert_expr     varchar(255)  null comment '指标值换算表达式(SpEL)，变量value为原始值'");
    assertThat(updateSql).contains("column_name = 'convert_expr'");
    assertThat(updateSql).contains("'value * 0.01'");
    assertThat(updateSql).contains(
        "'A_voltage'", "'B_voltage'", "'C_voltage'",
        "'A_current'", "'B_current'", "'C_current'", "'electricity'");
}
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: FAIL，`convert_expr` 尚未存在、增量 SQL 文件不存在。

- [ ] **Step 3: 实现字段与 SQL**

`GisDeviceMetricConfig.java` 在 `dataType` 字段后增加：

```java
    /**
     * 指标值换算表达式(SpEL)，变量value为原始值。
     */
    private String convertExpr;
```

`GisDeviceMetricConfigBo.java` 在 `dataType` 字段后增加：

```java
    /** 指标值换算表达式(SpEL)，变量value为原始值。 */
    private String convertExpr;
```

`GisDeviceMetricConfigVo.java` 在 `dataType` 字段后增加：

```java
    /** 指标值换算表达式(SpEL)，变量value为原始值。 */
    private String convertExpr;
```

`script/sql/gis.sql` 的 `gis_device_metric_config` 建表语句中 `data_type` 列后增加：

```sql
    convert_expr     varchar(255)  null comment '指标值换算表达式(SpEL)，变量value为原始值',
```

新建 `script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql`：

```sql
-- GIS指标配置新增SpEL换算表达式；存量FBOX电压/电流/电量配置回填 ÷100。
set @metric_convert_expr_exists := (
    select count(*)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_metric_config'
      and column_name = 'convert_expr'
);
set @add_metric_convert_expr_sql := if(
    @metric_convert_expr_exists = 0,
    'alter table gis_device_metric_config add column convert_expr varchar(255) null comment ''指标值换算表达式(SpEL)，变量value为原始值'' after data_type',
    'select 1'
);
prepare add_metric_convert_expr_stmt from @add_metric_convert_expr_sql;
execute add_metric_convert_expr_stmt;
deallocate prepare add_metric_convert_expr_stmt;

update gis_device_metric_config
set convert_expr = 'value * 0.01'
where convert_expr is null
  and source_field in ('A_voltage', 'B_voltage', 'C_voltage', 'A_current', 'B_current', 'C_current', 'electricity');
```

- [ ] **Step 4: 运行测试确认通过**

Run: 同 Step 2 命令
Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceMetricConfig.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceMetricConfigBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceMetricConfigVo.java \
  script/sql/gis.sql script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java
git commit -m "feat(gis): 指标配置新增SpEL换算表达式字段及迁移脚本"
```

---

### Task 2: 受限 SpEL 换算服务

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMetricValueConvertService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMetricValueConvertServiceTest.java`

**Interfaces:**
- Consumes: 无。
- Produces: `GisMetricValueConvertService`（Spring `@Service`），公共方法：
  - `String convert(String rawValue, String expression)`：表达式为空返回原值；结果 `null` 返回原值；`BigDecimal`/`Number` 去尾零转普通字符串；其他类型 `String.valueOf`。
  - `void validate(String expression)`：空表达式直接返回，否则用样例值 `"1"` 解析并求值，失败抛 `IllegalArgumentException`。

- [ ] **Step 1: 编写失败测试**

新建 `GisMetricValueConvertServiceTest`：

```java
package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 指标值SpEL换算服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMetricValueConvertServiceTest {

    private final GisMetricValueConvertService service = new GisMetricValueConvertService();

    @Test
    void multipliesNumericValue() {
        assertThat(service.convert("23717", "value * 0.01")).isEqualTo("237.17");
    }

    @Test
    void supportsOffsetAndRegisteredFunctions() {
        assertThat(service.convert("18", "#round(value * 0.125, 1)")).isEqualTo("2.3");
        assertThat(service.convert("-3", "#abs(value)")).isEqualTo("3");
    }

    @Test
    void passesThroughBlankExpression() {
        assertThat(service.convert("123", null)).isEqualTo("123");
        assertThat(service.convert("123", "  ")).isEqualTo("123");
    }

    @Test
    void passesThroughNullResult() {
        assertThat(service.convert("123", "value > 999 ? 1 : null")).isEqualTo("123");
    }

    @Test
    void rejectsTypeReference() {
        assertThatThrownBy(() -> service.convert("1", "T(java.lang.Runtime).getRuntime()"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsConstructorAndBeanReference() {
        assertThatThrownBy(() -> service.convert("1", "new java.lang.Object()"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.convert("1", "@bean"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsArbitraryMethodChains() {
        assertThatThrownBy(() -> service.convert("1", "''.getClass().forName('java.lang.Runtime')"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validatesExpression() {
        assertThatCode(() -> service.validate("value * 2")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.validate("value ** 2"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMetricValueConvertServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: FAIL，类不存在。

- [ ] **Step 3: 实现换算服务**

新建 `GisMetricValueConvertService.java`：

```java
package org.dromara.gis.service.support;

import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.MethodFilter;
import org.springframework.expression.spel.SpelMessage;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.ReflectiveMethodResolver;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 指标值SpEL换算服务，仅支持单值表达式，变量名为value。
 *
 * @author Liu Hao
 */
@Service
public class GisMetricValueConvertService {

    /** 允许调用的实例方法名白名单，仅限数值/字符串常用方法。 */
    private static final Set<String> SAFE_METHOD_NAMES = Set.of(
        "abs", "add", "charAt", "compareTo", "concat", "contains", "divide", "doubleValue",
        "endsWith", "floatValue", "intValue", "isEmpty", "isBlank", "length", "longValue",
        "max", "min", "movePointLeft", "movePointRight", "multiply", "negate", "pow",
        "replace", "setScale", "startsWith", "strip", "stripLeading", "stripTrailing",
        "stripTrailingZeros", "substring", "subtract", "toLowerCase", "toPlainString",
        "toUpperCase", "trim");

    private final SpelExpressionParser parser = new SpelExpressionParser();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    /**
     * 按表达式换算原始指标值。
     *
     * @param rawValue   原始指标值
     * @param expression SpEL表达式，变量value为原始值
     * @return 换算后的字符串
     */
    public String convert(String rawValue, String expression) {
        if (rawValue == null || expression == null || expression.isBlank()) {
            return rawValue;
        }
        Object result;
        try {
            result = expressionCache.computeIfAbsent(expression, parser::parseExpression)
                .getValue(restrictedContext(rawValue));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("指标换算表达式执行失败：" + expression + "，" + ex.getMessage(), ex);
        }
        if (result == null) {
            return rawValue;
        }
        if (result instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (result instanceof Number number) {
            return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(result);
    }

    /**
     * 校验表达式是否可解析并可用样例值求值。
     *
     * @param expression SpEL表达式
     */
    public void validate(String expression) {
        if (expression == null || expression.isBlank()) {
            return;
        }
        try {
            expressionCache.computeIfAbsent(expression, parser::parseExpression)
                .getValue(restrictedContext("1"));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("指标换算表达式不合法：" + expression + "，" + ex.getMessage(), ex);
        }
    }

    private StandardEvaluationContext restrictedContext(String rawValue) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setRootObject(toNumeric(rawValue));
        context.setPropertyAccessors(List.of(new ValuePropertyAccessor()));
        context.setVariable("round", function("round", Object.class, int.class));
        context.setVariable("abs", function("abs", Object.class));
        context.setVariable("floor", function("floor", Object.class));
        context.setVariable("ceil", function("ceil", Object.class));
        context.setTypeLocator(typeName -> {
            throw new org.springframework.expression.spel.SpelEvaluationException(SpelMessage.TYPE_NOT_FOUND, typeName);
        });
        context.setConstructorResolvers(List.of((ctx, name, arguments) -> null));
        ReflectiveMethodResolver methodResolver = new ReflectiveMethodResolver();
        methodResolver.registerMethodFilter(BigDecimal.class, restrictedMethodFilter());
        methodResolver.registerMethodFilter(String.class, restrictedMethodFilter());
        context.setMethodResolvers(List.of(methodResolver));
        return context;
    }

    /**
     * 只读属性访问器，把根对象的值暴露为value属性。
     */
    static final class ValuePropertyAccessor implements PropertyAccessor {

        @Override
        public Class<?>[] getSpecificTargetClasses() {
            return null;
        }

        @Override
        public boolean canRead(EvaluationContext context, Object target, String name) {
            return "value".equals(name);
        }

        @Override
        public TypedValue read(EvaluationContext context, Object target, String name) {
            return new TypedValue(target);
        }

        @Override
        public boolean canWrite(EvaluationContext context, Object target, String name) {
            return false;
        }

        @Override
        public void write(EvaluationContext context, Object target, String name, Object newValue) {
            throw new UnsupportedOperationException("换算表达式不支持写操作");
        }
    }

    private MethodFilter restrictedMethodFilter() {
        return methods -> {
            List<Method> allowed = new ArrayList<>();
            for (Method method : methods) {
                boolean toStringOnlyOnObject = method.getDeclaringClass() == Object.class
                    ? "toString".equals(method.getName()) : true;
                if (SAFE_METHOD_NAMES.contains(method.getName()) && toStringOnlyOnObject) {
                    allowed.add(method);
                }
            }
            return allowed;
        };
    }

    private Method function(String name, Class<?>... parameterTypes) {
        try {
            return GisMetricValueFunctions.class.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException("换算内置函数注册失败：" + name, ex);
        }
    }

    private Object toNumeric(String rawValue) {
        try {
            return new BigDecimal(rawValue.trim());
        } catch (NumberFormatException ex) {
            return rawValue;
        }
    }

    /**
     * SpEL内置安全函数。
     */
    static final class GisMetricValueFunctions {

        private GisMetricValueFunctions() {
        }

        /** 四舍五入到指定小数位。 */
        public static Object round(Object value, int scale) {
            return toDecimal(value).setScale(scale, RoundingMode.HALF_UP);
        }

        /** 绝对值。 */
        public static Object abs(Object value) {
            return toDecimal(value).abs();
        }

        /** 向下取整。 */
        public static Object floor(Object value) {
            return toDecimal(value).setScale(0, RoundingMode.FLOOR);
        }

        /** 向上取整。 */
        public static Object ceil(Object value) {
            return toDecimal(value).setScale(0, RoundingMode.CEILING);
        }

        private static BigDecimal toDecimal(Object value) {
            if (value instanceof BigDecimal decimal) {
                return decimal;
            }
            if (value instanceof Number number) {
                return new BigDecimal(number.toString());
            }
            return new BigDecimal(String.valueOf(value));
        }
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: 同 Step 2 命令
Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMetricValueConvertService.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMetricValueConvertServiceTest.java
git commit -m "feat(gis): 新增受限SpEL指标值换算服务"
```

---

### Task 3: 监测数据写入统一应用换算

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMetricValueConvertService.convert(String, String)`、`GisDeviceMetricConfigVo.getConvertExpr()`。
- Produces: `GisMonitorDataWriteServiceImpl` 构造函数新增参数 `GisMetricValueConvertService metricValueConvertService`（最后一个参数）；`write()` 在 `requireMetric()` 之后、`resolveRawData()` 之前应用换算并更新 `bo.metricValue`。

- [ ] **Step 1: 编写失败测试**

在 `GisMonitorDataWriteServiceImplTest` 中新增两个测试（放在 `writeAbnormalDataUpdatesLatest` 之后），并在 `TestConfig` 增加换算服务 Bean：

```java
    /**
     * 写入口对带换算表达式的配置先换算再做最小值/最大值校验。
     */
    @Test
    void writeAppliesConvertExpressionBeforeMinMaxValidation() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 10D);
        metric.setConvertExpr("value * 0.1");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);
        when(rawDataMapper.insert(ArgumentMatchers.<GisDeviceRawData>any())).thenAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(100L);
            return 1;
        });
        when(latestMapper.selectByDeviceIdAndMetricCode(10L, "FLOW")).thenReturn(null);
        when(latestMapper.insert(ArgumentMatchers.<GisMonitorDataLatest>any())).thenReturn(1);

        GisMonitorDataWriteBo bo = writeBo();
        bo.setMetricValue("80");
        service.write(bo);

        verify(latestMapper).insert(ArgumentMatchers.<GisMonitorDataLatest>argThat(latest ->
            "8".equals(latest.getMetricValue()) && "NORMAL".equals(latest.getDataStatus())));
        verify(tdengineStore).insertBatch(ArgumentMatchers.<List<GisMonitorDataHistoryTaos>>argThat(rows ->
            rows.size() == 1 && "NORMAL".equals(rows.get(0).getDataStatus())));
    }

    /**
     * 换算表达式执行失败时拒绝写入，不产生原始数据与最新数据。
     */
    @Test
    void writeFailsWhenConvertExpressionEvaluationFails() {
        GisMonitorDeviceVo device = device("FLOW", "0");
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "m3/h", 0D, 100D);
        metric.setConvertExpr("value *");
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(metricConfigMapper.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW")).thenReturn(metric);

        assertThatThrownBy(() -> service.write(writeBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指标换算");

        verify(rawDataMapper, never()).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(latestMapper, never()).insert(ArgumentMatchers.<GisMonitorDataLatest>any());
    }
```

`TestConfig` 增加 Bean 并把换算服务注入 `service` 构造函数：

```java
        /**
         * 指标值SpEL换算服务。
         *
         * @return 换算服务
         */
        @Bean
        GisMetricValueConvertService metricValueConvertService() {
            return new GisMetricValueConvertService();
        }
```

`service` Bean 方法签名增加参数 `GisMetricValueConvertService metricValueConvertService`，构造调用末尾追加 `metricValueConvertService`。

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: FAIL，两个新测试因尚未实现换算而失败/编译失败。

- [ ] **Step 3: 实现写服务接入**

`GisMonitorDataWriteServiceImpl`：

1. 类上新增字段并加入构造函数参数（`@RequiredArgsConstructor` 自动生成，参数追加在最后）：

```java
    private final GisMetricValueConvertService metricValueConvertService;
```

2. `write()` 中 `requireMetric(device, bo)` 之后插入换算逻辑：

```java
        GisDeviceMetricConfigVo metric = requireMetric(device, bo);
        applyMetricValueConversion(bo, metric);
```

3. 新增私有方法：

```java
    /**
     * 按指标配置的SpEL表达式换算原始指标值。
     *
     * @param bo     监测数据写入请求
     * @param metric 指标配置
     */
    private void applyMetricValueConversion(GisMonitorDataWriteBo bo, GisDeviceMetricConfigVo metric) {
        if (StringUtils.isBlank(metric.getConvertExpr())) {
            return;
        }
        try {
            bo.setMetricValue(metricValueConvertService.convert(bo.getMetricValue(), metric.getConvertExpr()));
        } catch (IllegalArgumentException ex) {
            throw new ServiceException("指标换算失败，指标编码：" + metric.getMetricCode() + "，" + ex.getMessage());
        }
    }
```

4. 新增 import：

```java
import org.dromara.gis.service.support.GisMetricValueConvertService;
```

- [ ] **Step 4: 运行测试确认通过**

Run: 同 Step 2 命令
Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java
git commit -m "feat(gis): 监测数据写入统一应用指标换算表达式"
```

---

### Task 4: 移除 FBOX 适配器硬编码换算

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java:29-35,155-163`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapterTest.java:50-70`

**Interfaces:**
- Consumes: 无。
- Produces: `FboxJsonMqttProtocolAdapter` 不再包含 `SCALED_FIELDS`，`parseTelemetry()` 返回原始字符串值，换算由写服务统一完成。

- [ ] **Step 1: 更新测试为失败状态**

修改 `FboxJsonMqttProtocolAdapterTest.scalesCabinetValuesAndPreservesBinaryStates`（方法名改为 `returnsRawValuesAndPreservesBinaryStates`），期望值改为原始字符串：

```java
    @Test
    void returnsRawValuesAndPreservesBinaryStates() {
        GisMqttTelemetryMessage cabinet = adapter.parseTelemetry(cabinetContext,
            "{\"A_voltage\":23717,\"A_current\":1234,\"electricity\":1111,\"hour\":15,\"minute\":32,\"second\":27}",
            List.of(metric("A_VOLTAGE", "A_voltage"), metric("A_CURRENT", "A_current"),
                metric("ELECTRICITY", "electricity")));
        assertThat(cabinet.metrics()).containsEntry("A_VOLTAGE", "23717")
            .containsEntry("A_CURRENT", "1234")
            .containsEntry("ELECTRICITY", "1111");

        GisMqttTelemetryMessage pump = adapter.parseTelemetry(pumpContext,
            "{\"mode\":0,\"status\":1,\"hour\":15,\"minute\":31,\"second\":58}",
            List.of(metric("PUMP_MODE", "mode"), metric("PUMP_STATUS", "status")));
        assertThat(pump.metrics()).containsEntry("PUMP_MODE", "0").containsEntry("PUMP_STATUS", "1");
        assertThat(pump.messageId()).isNotBlank();
    }
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=FboxJsonMqttProtocolAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: FAIL，适配器仍返回换算后的值。

- [ ] **Step 3: 实现适配器简化**

`FboxJsonMqttProtocolAdapter`：

1. 删除 `SCALED_FIELDS` 常量及其 import（不再使用 `Set`）。
2. `parseTelemetry()` 中调用改为：

```java
                    metrics.put(metric.getMetricCode(), normalize(value));
```

3. `normalize()` 替换为：

```java
    private String normalize(JsonNode value) {
        return value.asString();
    }
```

4. 无需调整 import：文件使用 `java.util.*` 通配导入，`List`、`Map`、`Comparator` 等仍在 `buildCommand`/`resolveCollectTime` 中使用。

- [ ] **Step 4: 运行测试确认通过**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=FboxJsonMqttProtocolAdapterTest,GenericJsonMqttProtocolAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapterTest.java
git commit -m "refactor(gis): 移除FBOX适配器硬编码字段换算"
```

---

### Task 5: 指标配置保存时校验换算表达式

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMetricValueConvertService.validate(String)`、`GisDeviceMetricConfig.getConvertExpr()`。
- Produces: 无新接口；`insertByBo`/`updateByBo` 保存前对非空 `convert_expr` 校验，非法表达式抛 `ServiceException`。

- [ ] **Step 1: 编写失败测试**

新建 `GisDeviceMetricConfigServiceImplTest`（沿用仓库内 Service 测试的 `@SpringJUnitConfig` + `GisTestConverterFactory` 模式，因为 `insertByBo` 内部使用 `MapstructUtils.convert` 需要 Spring 上下文的 `Converter` Bean）：

```java
package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS设备指标配置Service测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceMetricConfigServiceImplTest.TestConfig.class)
class GisDeviceMetricConfigServiceImplTest {

    @Autowired
    private GisDeviceMetricConfigMapper metricConfigMapper;

    @Autowired
    private GisDeviceMetricConfigServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(metricConfigMapper);
    }

    @Test
    void insertAcceptsValidConvertExpression() {
        when(metricConfigMapper.existsByBrandModelAndMetricCode(anyString(), anyString(), anyString(), any()))
            .thenReturn(false);
        when(metricConfigMapper.insert(any(GisDeviceMetricConfig.class))).thenReturn(1);

        assertThatCode(() -> service.insertByBo(bo("value * 0.01"))).doesNotThrowAnyException();
    }

    @Test
    void insertRejectsInvalidConvertExpression() {
        assertThatThrownBy(() -> service.insertByBo(bo("value *")))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指标换算表达式不合法");
    }

    private GisDeviceMetricConfigBo bo(String convertExpr) {
        GisDeviceMetricConfigBo bo = new GisDeviceMetricConfigBo();
        bo.setDeviceBrand("FBOX");
        bo.setDeviceModel("PUMP");
        bo.setMetricCode("A_VOLTAGE");
        bo.setMetricName("A相电压");
        bo.setDataType("NUMBER");
        bo.setConvertExpr(convertExpr);
        return bo;
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        /**
         * 指标配置Mapper。
         *
         * @return 指标配置Mapper
         */
        @Bean
        GisDeviceMetricConfigMapper metricConfigMapper() {
            return mock(GisDeviceMetricConfigMapper.class);
        }

        /**
         * 指标配置缓存服务。
         *
         * @param metricConfigMapper 指标配置Mapper
         * @return 指标配置缓存服务
         */
        @Bean
        GisDeviceMetricConfigCacheService metricConfigCacheService(GisDeviceMetricConfigMapper metricConfigMapper) {
            return new GisDeviceMetricConfigCacheService(metricConfigMapper);
        }

        /**
         * 指标值SpEL换算服务。
         *
         * @return 换算服务
         */
        @Bean
        GisMetricValueConvertService metricValueConvertService() {
            return new GisMetricValueConvertService();
        }

        /**
         * 指标配置Service。
         *
         * @param metricConfigMapper      指标配置Mapper
         * @param metricConfigCacheService 指标配置缓存服务
         * @param metricValueConvertService 指标值SpEL换算服务
         * @return 指标配置Service
         */
        @Bean
        GisDeviceMetricConfigServiceImpl service(
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceMetricConfigCacheService metricConfigCacheService,
            GisMetricValueConvertService metricValueConvertService
        ) {
            return new GisDeviceMetricConfigServiceImpl(
                metricConfigMapper, metricConfigCacheService, metricValueConvertService);
        }

        /**
         * Spring工具。
         *
         * @return Spring工具
         */
        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        /**
         * MapStruct Plus转换器。
         *
         * @param applicationContext Spring上下文
         * @return 转换器
         */
        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceMetricConfigServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```
Expected: FAIL，构造参数不匹配（编译失败）。

- [ ] **Step 3: 实现保存前校验**

`GisDeviceMetricConfigServiceImpl`：

1. 类上新增字段：

```java
    private final GisMetricValueConvertService metricValueConvertService;
```

2. import 增加：

```java
import org.dromara.gis.service.support.GisMetricValueConvertService;
```

3. `validEntityBeforeSave()` 中 `minValue`/`maxValue` 校验块之后、`existsByBrandModelAndMetricCode` 之前增加：

```java
        if (StringUtils.isNotBlank(entity.getConvertExpr())) {
            try {
                metricValueConvertService.validate(entity.getConvertExpr());
            } catch (IllegalArgumentException ex) {
                throw new ServiceException(ex.getMessage());
            }
        }
```

- [ ] **Step 4: 运行测试确认通过**

Run: 同 Step 2 命令
Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImplTest.java
git commit -m "feat(gis): 指标配置保存时校验换算表达式"
```

---

### Task 6: 前端指标配置页新增换算表达式字段

**Files**（均在 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web` 仓库）:
- Modify: `src/api/gis/device-metric-config/model.d.ts`
- Modify: `src/views/gisControl/device-metric-config/index.vue`
- Modify: `src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts`

**Interfaces:**
- Consumes: 后端新增字段 `convertExpr`。
- Produces: `GisDeviceMetricConfigVO.convertExpr?: string`；表单字段 `convertExpr`（Input）；表格列 `convertExpr`；详情项 `convertExpr`。

- [ ] **Step 1: 更新 schema 测试为失败状态**

在 `device-metric-config-schema.test.ts` 的 `shows source field path after metric code in table columns` 之后新增：

```ts
  it('exposes convert expression in model, form, table, and detail', () => {
    const source = readFileSync(viewPath, 'utf8');
    const modelSource = readFileSync(modelPath, 'utf8');
    const formBlock = source.slice(
      source.indexOf('const formSchema'),
      source.indexOf('const columns'),
    );
    const columnsBlock = source.slice(
      source.indexOf('const columns'),
      source.indexOf('const detailFields'),
    );
    const detailBlock = source.slice(
      source.indexOf('const detailFields'),
      source.indexOf('const searchFormRef'),
    );

    expect(modelSource).toContain('convertExpr?: string');
    expect(formBlock).toContain("fieldName: 'convertExpr'");
    expect(formBlock).toContain("label: '换算表达式'");
    expect(columnsBlock).toContain("field: 'convertExpr'");
    expect(columnsBlock).toContain("title: '换算表达式'");
    expect(detailBlock).toContain("field: 'convertExpr'");
    expect(detailBlock).toContain("label: '换算表达式'");
  });
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm test:unit -- src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
```
Expected: FAIL，`convertExpr` 尚未存在。

- [ ] **Step 3: 实现字段**

`src/api/gis/device-metric-config/model.d.ts` 在 `sourceField?: string;` 后增加：

```ts
  convertExpr?: string;
```

`src/views/gisControl/device-metric-config/index.vue` 的 `formSchema` 在 `sourceField` 项后增加：

```ts
  {
    component: 'Input',
    componentProps: {
      placeholder: '如 value * 0.01，变量 value 为原始值',
    },
    fieldName: 'convertExpr',
    label: '换算表达式',
  },
```

`columns` 在 `sourceField` 列后增加：

```ts
  { field: 'convertExpr', minWidth: 180, title: '换算表达式' },
```

`detailFields` 在 `sourceField` 项后增加：

```ts
  { field: 'convertExpr', label: '换算表达式' },
```

- [ ] **Step 4: 运行测试与类型检查确认通过**

Run:
```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm test:unit -- src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
```
Expected: PASS

Run:
```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm typecheck
```
Expected: 无新增类型错误

- [ ] **Step 5: 提交**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/api/gis/device-metric-config/model.d.ts \
  src/views/gisControl/device-metric-config/index.vue \
  src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts
git commit -m "feat(gis-web): 指标配置页新增换算表达式字段"
```

---

## 收尾验证

全部任务完成后，在后端仓库运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMetricValueConvertServiceTest,GisMonitorDataWriteServiceImplTest,GisDeviceMetricConfigServiceImplTest,FboxJsonMqttProtocolAdapterTest,GenericJsonMqttProtocolAdapterTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 全部 PASS。另运行 `git diff --check` 确认无空白错误。
