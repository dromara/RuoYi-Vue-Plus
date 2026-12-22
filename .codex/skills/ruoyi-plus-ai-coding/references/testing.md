# Maven 多模块测试

先核对目标模块的依赖、测试配置和已有用例。优先扩展现有框架。缺少运行环境时，先核实仓库约定并补齐运行目标用例所需的最小配置，避免并行引入第二套框架。记录执行命令、实际通过、失败和跳过数量，以及受阻原因和未验证范围。

使用 JDK 21 或更高版本，在仓库根目录执行 Maven 命令。以生成器为例，运行 `mvn -pl ruoyi-modules/ruoyi-gen -am test`。按实际模块替换路径。指定单个类时使用以下命令形式，先确认测试类存在。

```bash
mvn -pl ruoyi-modules/ruoyi-gen -am "-Dtest=GeneratedBusinessCodeTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

该选项允许依赖模块没有匹配用例，也会掩盖类名拼错。核对目标模块本次 `target/surefire-reports` 中的类名和执行数，零执行、全部跳过或只有旧报告均不能算通过。区分纯单测与依赖数据库、Redis 等服务的集成测试。

批量查询优先复用 `selectVoByIds` 等已有接口，验证查询次数、空集合、重复或缺失 ID、排序和数据权限。异步和虚拟线程任务核对事务边界、租户上下文传递与清理，测试超时、取消及异常传播。
