# 企业公开信息抓取

脚本：`tools/enterprise_info_crawler.py`

## 安装依赖

```bash
python3 -m pip install --user openpyxl requests beautifulsoup4
```

## 运行

```bash
python3 tools/enterprise_info_crawler.py \
  --input /Users/ahao/Downloads/企业导入模板.xlsx \
  --output /Users/ahao/Downloads/企业导入模板_爬取结果.xlsx \
  --cache /Users/ahao/Downloads/企业导入模板_爬取缓存.json \
  --delay 1.2
```

脚本只访问无需登录的公开搜索摘要（默认包含移动版搜狗、搜狗和 360 搜索），不访问天眼查登录后页面，也不绕过验证码。移动版搜狗通常能提供企业卡中的法定代表人、经营范围、联系人和电话；统一社会信用代码依赖搜索摘要是否公开展示。遇到搜索源限流或验证码时不会把空结果写入来源缓存，稍后可直接用同一个缓存继续运行。

查不到或无法确认企业匹配关系的字段保持为空；重复企业名称复用结果，输出仍严格保持原 Excel 行顺序。建议使用较低请求频率，例如 `--delay 5`，并分批运行，避免触发公开搜索的反爬限制。
