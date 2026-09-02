# 管线图层 SLD 分级显示优化

管线 WMS 图层低缩放层级渲染慢的根治方案：远景只画主干管，近景画全部管线。
对应样式已保存在本目录：

| 文件 | GeoServer 样式名 | 作用图层 |
|---|---|---|
| `污水线.sld` | `nandaGIS:污水线` | `qj_wsx`（污水组 qj_wsz 成员）|
| `雨水线.sld` | `nandaGIS:雨水线` | `qj_ysx`（雨水组 qj_ysz 成员）|

## 分级规则

- `scale >= 60000`（约 z13 及更远）：只画 **管径 ≥ 500** 的主干管
- `scale < 60000`（约 z14 起）：画全部管线
- 箭头、管径/材质标注：沿用原有规则（scale ≤ 2000 才显示，未改动）
- 点样式（污水点_井 / 雨水点_井 / 雨水点_簏）已有 scale ≤ 2000 限制，**无需改动**

## 可调参数（SLD 内有注释标注）

- 主干管阈值：两处 `<ogc:Literal>500</ogc:Literal>`，想更稀改 600 / 800
- 远近景分界：`60000`（MinScaleDenominator / MaxScaleDenominator）

## 应用步骤（样式改动后必须清缓存重建）

1. GeoServer → 数据 → 样式 → 污水线 → 编辑 → 全选替换为本目录 `污水线.sld` 内容 → 保存
2. 同样操作 `雨水线.sld`
3. 验证：数据 → 图层预览 → qj_wsx OpenLayers 预览；远景应只有主干管，街道级全部管线+箭头+标注
4. **清缓存**：切片缓存 → 切片图层 → qj_wsz、qj_ysz → 生成/清除 → 任务类型 Truncate，Grid Set 选 `WebMercatorQuad`，格式 image/png，提交
5. **重新 Seed**：对 qj_wsz、qj_ysz 各提交 Seed（WebMercatorQuad / image/png / zoom 0~16 / 线程 2）

## 已知取舍

- 污水线有 ~1400 条管径为空（`''`）的管线：数值过滤不成立，**远景不显示，近景正常**
- 雨水线管径为 `0` 的 ~120 条同样远景不显示
- 相关背景：见 GWC 缓存优化方案（vite 代理 `gwc/service/wms` + WMS 1.1.1 + 逐图层 WmsLayer）
