# =============================================================================
# Redis 非敏感配置模板；密码通过容器环境变量传入启动命令。
# 首次部署复制到 ${DATA_ROOT}/redis/conf/redis.conf，后续保留现场配置。
# =============================================================================

# 监听与保护
bind 0.0.0.0
protected-mode yes
port 6379

# 密码由容器环境变量通过启动参数传入

# 官方 Redis 镜像会初始化 /data 的权限
dir /data

# RDB：15 分钟 1 次变更 / 5 分钟 10 次 / 1 分钟 10000 次
save 900 1
save 300 10
save 60 10000
rdbcompression yes
dbfilename dump.rdb

# AOF
appendonly yes
appendfilename "appendonly.aof"
appendfsync everysec
# 断电等异常关机可能留下少量零填充的 AOF 尾部；Redis 8+ 允许跳过最多 1MB（1048576 字节）的损坏尾部，
# 避免像 2026-10-30 生产故障那样因 606 字节零填充而无法启动。
aof-load-truncated yes
aof-load-corrupt-tail-max-size 1048576

# 内存与淘汰策略（按需调整 maxmemory）
# maxmemory 2gb
# maxmemory-policy allkeys-lru

# 慢查询
slowlog-log-slower-than 10000
slowlog-max-len 128
