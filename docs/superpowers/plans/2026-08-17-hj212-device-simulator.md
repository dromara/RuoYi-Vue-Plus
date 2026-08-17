# HJ212 独立设备模拟器实施计划

> **执行说明：** 按任务逐项执行，每一步完成后运行对应验证。当前使用本会话内联执行。

**目标：** 新增一个独立 Java `main` 设备模拟器，保持 TCP 长连接，每 5 秒向 HJ212 服务端发送有效实时上报。

**架构：** 模拟器和聚焦测试放在 `ruoyi-modules/ruoyi-gis/src/test/java`，不进入生产构建。报文生成和应答解析使用确定性的包级方法，Socket 生命周期封装在 main 运行器中，复用现有 `GisHj212Crc` 与 `GisHj212ProtocolCodec`。

**技术栈：** Java 21 编译目标、JDK `Socket`、JUnit 5、AssertJ、现有 HJ212 协议类；运行环境使用 JDK 25。

## 全局约束

- 模拟器是独立 TCP 客户端，不启动 Spring Boot，不调用服务端 Bean。
- 模拟器只放测试源码，不修改生产依赖和应用配置。
- 默认连接 `127.0.0.1:9021`，默认设备 `HJ212-001`，默认间隔 5 秒。
- 密码不得明文打印。
- 报文必须使用 `CN=2011`、`ST=32`、`Flag=5`、动态 `QN/DataTime`、正确 ASCII 长度、CRC16 和 CRLF。
- 参数错误或 Socket 失败必须明确退出，不执行无限重连。

### Task 1：用失败测试锁定模拟器契约

**文件：**
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/simulator/GisHj212DeviceSimulatorTest.java`
- 新增：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/simulator/GisHj212DeviceSimulator.java`

**接口：**
- `parseArgs(String[] args)` 返回包含 host、port、设备编号、密码和正数间隔的不可变 `Config`。
- `buildRealtimeFrame(Config, LocalDateTime, double, double)` 返回完整 HJ212 实时帧。
- `decodeResponse(String)` 使用现有协议编解码器返回 `GisHj212Message`。

- [x] 编写默认/显式参数、非法端口/间隔、动态时间和两个指标、字面量 `CN=9014/QnRtn=1` 应答测试。
- [x] 运行 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisHj212DeviceSimulatorTest test`，确认类不存在导致红灯。
- [x] 实现 `Config`、参数校验、CRC 报文生成和应答解码。
- [x] 重新运行聚焦测试并确认通过。

### Task 2：实现持续 TCP 上报 main

**文件：**
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/simulator/GisHj212DeviceSimulator.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/simulator/GisHj212DeviceSimulatorTest.java`

**接口：**
- `main(String[] args)` 建立一次连接，持续发送报文，打印非敏感进度，参数或 Socket 出错时退出。

- [x] 使用本地 `ServerSocket` 测试 CRLF 半包应答，证明读取不会提前返回。
- [x] 在 Socket 循环实现前运行聚焦测试并确认缺少 `readFrame` 导致红灯。
- [x] 实现连接/读取超时、复用同一输入输出流、动态指标、应答日志和关闭钩子。
- [x] 测试 helper 使用确定性字面量应答，运行日志对 `PW` 脱敏。
- [x] 重新运行聚焦测试并确认通过。

### Task 3：最终验证和使用说明

- [x] 使用 `maven.test.skip=false` 运行模拟器聚焦测试。
- [x] 运行 HJ212 协议、TCP 回环和生命周期测试。
- [x] 运行 `git diff --check`，保留用户已有工作区改动。
- [x] 整理 IDE 运行参数和数据库/设备前置条件。

## 验证结果

HJ212 聚焦组合共 4 个测试类、34 个测试通过。`ruoyi-gis` 模块完整测试执行 473 个测试时仍有既有基线失败，与模拟器文件无关，详见本轮执行输出。
