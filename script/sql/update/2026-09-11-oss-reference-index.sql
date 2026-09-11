-- ----------------------------
-- OSS 无引用文件管理：引用列索引补齐 + gis_layer 删除标志归一化
-- 适用数据库：MySQL 8
--
-- 配套后端：
--   SysOssMapper#selectReferenceCounts（按引用点 UNION ALL 反查）
--   OssReferenceSqlBuilder（列表 NOT EXISTS 筛选）
--
-- 说明：
--   1. 无引用判定依赖对每个引用列的反查，缺失索引会退化为全表扫描；
--   2. gis_layer.del_flag 允许 NULL 且未启用逻辑删除，反查按 del_flag = '0' 判定「未被删除」，
--      这里把历史 NULL 归一化为 '0'，避免在用图层被误判为无引用；
--   3. gis_attachment 的两个 oss 列在基础脚本中已有索引，此处幂等补齐以防环境缺索引。
-- ----------------------------

set @schema_name = database();

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.statistics
            where table_schema = @schema_name
              and table_name = 'gis_layer'
              and index_name = 'idx_gis_layer_oss_id'
        ),
        'select 1',
        'alter table gis_layer add key idx_gis_layer_oss_id (oss_id)'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.statistics
            where table_schema = @schema_name
              and table_name = 'sys_user'
              and index_name = 'idx_sys_user_avatar'
        ),
        'select 1',
        'alter table sys_user add key idx_sys_user_avatar (avatar)'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.statistics
            where table_schema = @schema_name
              and table_name = 'gis_attachment'
              and index_name = 'idx_gis_attachment_oss_id'
        ),
        'select 1',
        'alter table gis_attachment add key idx_gis_attachment_oss_id (oss_id)'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.statistics
            where table_schema = @schema_name
              and table_name = 'gis_attachment'
              and index_name = 'idx_gis_attachment_thumbnail_oss_id'
        ),
        'select 1',
        'alter table gis_attachment add key idx_gis_attachment_thumbnail_oss_id (thumbnail_oss_id)'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

-- 归一化 gis_layer 的删除标志，避免 NULL 被反查判为「已删除」
update gis_layer set del_flag = '0' where del_flag is null;
