# Map Popup Detail Card 主题样式设计

## 目标

调整 `map-popup-detail-card` 的背景色：亮色主题使用 `#F1F7FE`，暗色主题保持清晰、协调且能够跟随 antdv-next 主题算法变化。

## 设计

- 亮色主题下，将卡片背景设置为 `#F1F7FE`。
- 暗色主题下，通过 `html.dark` 主题选择器覆盖卡片背景，使用 `var(--ant-color-primary-bg)`。
- 保留现有边框、文字、圆角和内边距样式，继续使用 antdv-next CSS Token。
- 改动仅限 `map-popup-detail-drawer.vue` 中的 `.map-popup-detail-card`，不影响抽屉底部、模拟器列表或其他卡片。

## 验证

- 检查 Vue 单文件组件样式能够通过项目 lint。
- 核对亮色和暗色选择器均存在，且亮色值精确为 `#F1F7FE`。
- 检查最终 diff，确保没有无关修改。
