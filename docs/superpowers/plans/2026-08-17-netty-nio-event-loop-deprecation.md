# Netty NioEventLoopGroup Deprecation Implementation Plan

> **For agentic workers:** Execute this plan task-by-task with verification after each step.

**Goal:** Remove the Netty 4.2 deprecation warning without changing HJ212 TCP thread counts or lifecycle behavior.

**Architecture:** Keep `EventLoopGroup` fields and `NioServerSocketChannel` unchanged. Construct boss and worker groups with `MultiThreadIoEventLoopGroup` using `NioIoHandler.newFactory()`.

**Tech Stack:** Java, Netty 4.2.15.Final, Maven, JUnit 5, AssertJ.

## Global Constraints

- Keep the change inside `ruoyi-modules/ruoyi-gis`.
- Preserve configured boss/worker thread counts and existing shutdown behavior.
- Do not modify unrelated working-tree changes.

### Task 1: Replace Deprecated NIO Event Loop Construction

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/hj212/netty/GisHj212TcpServer.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/netty/GisHj212TcpServerPolicyTest.java`

- [x] Add a lifecycle test asserting boss and worker groups are exactly `MultiThreadIoEventLoopGroup`.
- [x] Run the focused test and verify it fails against `NioEventLoopGroup`.
- [x] Replace both constructors with `new MultiThreadIoEventLoopGroup(threadCount, NioIoHandler.newFactory())`.
- [x] Run the focused test and the GIS module test suite.
