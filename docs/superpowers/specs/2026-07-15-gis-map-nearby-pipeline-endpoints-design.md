# 管网周边设施双端点查询设计

## 背景

`/gis/map/nearby` 原实现按单个中心点查询周边设施。管网是线要素，没有业务中心点，地图详情中 `longitude/latitude` 保持为空；因此以 `bizType=PIPELINE` 查询周边设施时会因中心点为空失败。

## 设计

- 显式传入 `longitude/latitude` 时继续优先使用显式中心点，兼容河道、管网等线要素由前端或调用方指定中心点的场景。
- 未显式传入中心点且源要素为管网时，不为管网推导中心点；改为读取管网关联的起点节点和终点节点坐标作为两个周边查询锚点。
- 候选设施距离按其到两个锚点的最小球面距离计算；同一设施只返回一次，距离使用最小值，并按该距离排序。
- 响应协议不新增字段。`centerLongitude/centerLatitude` 在管网双端点场景返回第一个有效锚点坐标，用于兼容旧前端展示；真实筛选和排序以双锚点计算为准。
- 若管网起点和终点节点都不存在或坐标不合法，仍按“周边查询中心点不能为空/不正确”的现有异常口径处理。

## 影响范围

- 后端服务：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- 后端测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- 文档台账：`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase2/README.md`

## 验收

- 新增测试覆盖管网周边设施使用起点和终点节点坐标，候选设施按最近端点距离返回。
- 保留显式中心点优先，不改变既有点要素周边查询行为。
- JDK 25 下运行 GIS 地图周边相关目标测试通过。
