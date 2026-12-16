# CopyUtils 使用与迁移指南

在依赖 ruoyi-common-core 的模块中导入 `org.dromara.common.core.utils.CopyUtils`。同名属性直接复制，无需在 BO、Entity、VO 上声明映射注解。Byte Buddy 依赖由 core 引入，版本随项目 BOM 管理。

## 常用写法

下面的 bo、entity、users、existing 分别是 SysUserBo、SysUser、List<SysUser> 和已有的 SysUserVo。

```java
import org.dromara.common.core.utils.CopyUtils;

SysUser saved = CopyUtils.copy(bo, SysUser.class);
SysUserVo vo = CopyUtils.copy(entity, SysUserVo.class);
CopyUtils.copy(entity, existing);
List<SysUserVo> views = CopyUtils.copy(users, SysUserVo.class);
Map<Long, SysUserVo> index = CopyUtils.copy(users, "userId", SysUserVo.class);

Map<String, Object> row = Map.of("userId", "42", "userName", "Ada");
SysUser user = CopyUtils.copy(row, SysUser.class);
CopyUtils.copy(row, saved);
List<SysUser> imported = CopyUtils.copy(List.of(row), SysUser.class);
```

已有对象重载会修改并返回传入的目标。对局部更新，先确认是否允许用 null 清空旧值。只更新少量属性时，可以显式赋值，或传入仅包含待更新键的 Map。外部输入先做字段白名单和业务校验，尤其是用户 ID、权限和审计字段。

## 异名、嵌套取值和自定义转换

优先在本次复制调用中声明局部映射。假设 Employee 有 Long 类型的 userId、String 类型的 status、Department 类型的 dept，EmployeeView 有 id、deptName、parentName、statusName。

```java
EmployeeView view = CopyUtils.copy(employee, EmployeeView.class, mapping -> mapping
    .map("userId", "id")
    .map("dept.name", "deptName")
    .map("dept.parent.name", "parentName", String::trim)
    .map("status", "statusName", (String status) -> switch (status) {
        case "0" -> "正常";
        case "1" -> "停用";
        default -> "未知";
    }));

List<EmployeeView> views = CopyUtils.copyList(employees, EmployeeView.class, mapping -> mapping
    .map("userId", "id")
    .map("status", "statusName", (String status) -> "0".equals(status) ? "正常" : "停用"));
```

单对象使用 `copy`，带局部规则的列表使用 `copyList`，避免和将 List 本身作为来源对象的 `copy` 重载产生歧义。字段改名和自定义转换都只作用于这次调用，不会修改全局映射。相同类型和规则会复用生成的复制器。

需要让某一类型对的规则始终生效时，仍可使用全局注册。以下配置应在第一次复制前执行一次。

```java
CopyUtils.configure(Employee.class, EmployeeView.class)
    .map("userId", "id")
    .map("dept.name", "deptName")
    .map("dept.parent.name", "parentName", String::trim)
    .map("status", "statusName", (String status) -> switch (status) {
        case "0" -> "正常";
        case "1" -> "停用";
        default -> "未知";
    })
    .register();

EmployeeView view = CopyUtils.copy(employee, EmployeeView.class);
List<EmployeeView> views = CopyUtils.copy(employees, EmployeeView.class);
```

- 参数顺序为来源属性路径、目标属性名、可选的转换函数。未配置的目标属性继续同名匹配。转换函数接收末级属性值，Lambda 参数类型要与 getter 返回的实际类型一致。
- `configure(...).register()` 规则以运行时来源类和目标类为单位，全局共享。相同类型对再次 register 会替换整套规则并清除旧复制器。不要在请求或循环中重复注册。代理子类、不同目标和反方向分别匹配。`copy(..., mapping)` 与 `copyList(..., mapping)` 的局部规则不会注册到全局。
- 只支持读取 Bean 路径，目标是一级属性。路径没有列表下标、通配符或 Map 键解析。要构造嵌套目标，可用函数返回完整子对象。
- 路径中途或末端为 null 会跳过函数，目标引用属性写入 null，基本类型保留原值。若需要默认值，可在复制后补齐。
- 无效路径或目标名会在配置时抛出异常。转换函数异常会向外传播，更新已有对象时已写入的字段不会回滚。函数应线程安全，避免在列表每行查询数据库。
- 配置只作用于 Bean 来源。Map 输入按键匹配 setter，先把别名或下划线键整理成目标属性名。

## 集合与嵌套对象

| 场景 | 行为 |
|---|---|
| Bean 或 List 来源为 null | 返回 null。直接传 null 字面量可能导致重载歧义，应使用有类型的变量 |
| 带局部映射的列表目标类型为 null | 返回 null |
| 空 List | 返回新的空 ArrayList |
| List 中含 null | 保留顺序和 null 位置。支持混合 Bean 和 Map 行 |
| List 按属性建 Map | 从源 Bean 读键，保留插入顺序，跳过 null 行。键可为 null，重复时后值覆盖。键名必须可读，泛型 K 需与 getter 一致 |
| 空 Map 或 null Map | 返回 null，已有目标不变。空 Map 行在列表中对应 null |
| Map 中缺键或未知键 | 不写入该属性。键区分大小写，允许首字母大写。显式 null 可清空引用属性 |
| 同名且类型可直接赋值 | 通常复用引用，包括数组、集合及可变子对象。修改前确认是否需要独立副本 |
| 不同类型的子 Bean | 可按同名属性递归复制。避免循环引用 |
| Bean 中 List<A> 到 List<B>、Map<K,A> 到 Map<K,B> | 元素和值为明确的 Bean 类型时可转换。Map 保留键，优先使用 List 和 Map 接口接收结果 |

列表重载的第二个参数是单个元素类型。多层泛型、通配符、Set 和顶层 Map 值转换应显式处理。以下示例假设 groups、rows 和 byId 均非 null。

```java
// groups 为 List<List<SysUser>>
List<List<SysUserVo>> result = groups.stream()
    .map(group -> CopyUtils.copy(group, SysUserVo.class))
    .toList();

// rows 为 List<Map<String, Object>>
List<SysUserVo> list = CopyUtils.copy(rows, SysUserVo.class);

// byId 为 Map<Long, SysUser>。直接 copy(byId, ...) 会按 Map 转 Bean 处理
Map<Long, SysUserVo> converted = LinkedHashMap.newLinkedHashMap(byId.size());
byId.forEach((key, value) -> converted.put(key, CopyUtils.copy(value, SysUserVo.class)));
```

## 类型、空值与排查

1. 使用公开、可实例化的目标 Bean 和公开无参构造器。即使更新已有对象，生成复制器也会解析构造器。使用公开 getXxx/isXxx 和 setXxx，避免重载 setter。记录类、不可变对象和构造器映射需要专门处理。
2. 对同名但缺少可读或可写方法的属性，默认匹配可能直接跳过。转换成功不代表所有字段都已赋值。排查时同时检查实际运行时类和目标值。
3. 支持常用数值包装类转换、字符串转数值、布尔、字符和枚举名称。数值缩窄可能截断或溢出，布尔字符串只有 true（忽略大小写）得到真，字符取首字符。日期、金额和复杂枚举建议使用显式转换函数。
4. 默认转换无法处理的值可能跳过。可空包装类型直接拆箱给基本类型时要防止空指针。没有全局忽略 null、自动反向规则或编译期完整性检查。
5. 首次遇到 Bean 类型对会生成复制器。批量操作直接传 List，避免循环注册配置。Map 行会缓存目标 setter。性能比较应在相同数据、预热和结果校验条件下进行。

## 从旧调用迁移

| 旧调用 | 替换方式 |
|---|---|
| BeanUtil.toBean(source, Target.class) 或 BeanUtil.copyProperties(source, Target.class) | CopyUtils.copy(source, Target.class) |
| BeanUtil.copyProperties(source, target) | CopyUtils.copy(source, target) |
| BeanUtil.copyToList(list, Target.class) | CopyUtils.copy(list, Target.class)，确认来源声明为 List |

- 检查旧注解、忽略字段、默认值及自定义转换。异名和自定义字段请通过 configure 显式配置。
- 检查 BaseMapperPlus 的单条、列表和分页 records。分页元数据继续由原分页逻辑管理。重新生成代码时检查 serviceImpl、bo 和 vo 模板。
- 操作日志按 OperLogEvent → SysOperLogBo → SysOperLog 验证。第一步 24 个来源字段同名同型，BO 独有的 params 保留空 Map，服务随后根据 IP 更新地点。
- 覆盖创建、更新、缺值、重复键、异名、集合元素的真实类型及高权限字段。模拟静态方法的测试同步改为 CopyUtils.copy，并保留直接执行真实复制器的契约测试。

在仓库根目录用 PowerShell 执行关键测试和生产调用检查。

```powershell
./mvnw.cmd -pl ruoyi-modules/ruoyi-system -am '-Dtest=CopyUtilsTest,SystemMappingContractTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
git grep -nE 'BeanUtil\.(toBean|copyProperties|copyToList)' -- '*/src/main/*'
```

实现见 [CopyUtils.java](src/main/java/org/dromara/common/core/utils/CopyUtils.java)，示例见 [CopyUtilsTest.java](src/test/java/org/dromara/common/core/utils/CopyUtilsTest.java) 和 [SystemMappingContractTest.java](../../ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/SystemMappingContractTest.java)。
