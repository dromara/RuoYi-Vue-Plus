---
name: nanda-ai-coding
description: nanda-gis AI 编码规范、关键约束等
---


# nanda-gis AI 编码规范

## 关键约束

1. **开发复盘流程**: 每次完成一个功能模块的开发或完成一轮端到端调试后，必须进行复盘：
    - 将遇到的问题、根因分析、解决方案追加到 [GIS-INTEGRATION-PITFALLS.md](GIS-INTEGRATION-PITFALLS.md)
    - 格式遵循: **现象 → 根因 → 解决方案 → 相关文件** 四段式
    - 更新本文件 (SKILL.md) 的"当前进度"和"已知问题"章节
    - 确保下次会话能从断点无缝继续
2. 开发gis相关的业务时表的前缀为gis_
3. GIS相关需求和开发需要再模块ruoyi-gis中进行
4. 类注释需要添加@author注解-Liu Hao

## 当前进度

- 2026-06-12：GIS 平台一期基础任务 4 已完成。新增企业管理后端 CRUD 分层，新增/修改企业后同步 `feature_type=enterprise` 的统一空间要素；目标测试 `GisEnterpriseServiceImplTest` 3/3 通过，`ruoyi-gis` 模块编译通过。

## 已知问题

- 企业删除关联校验当前通过 `GisEnterpriseMapper.countAssociations` 预留扩展点实现，现阶段返回 `0L`；后续排口、应急池、归档等模块完成后需要补真实关联统计。
