-- ----------------------------
-- GIS 通用附件 URL 持久化调整
-- 适用数据库：MySQL 8
-- ----------------------------

set @schema_name = database();

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.columns
            where table_schema = @schema_name
              and table_name = 'gis_attachment'
              and column_name = 'thumbnail_oss_id'
        ),
        'select 1',
        'alter table gis_attachment add column thumbnail_oss_id bigint null comment ''缩略图OSS对象ID'' after oss_id'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.columns
            where table_schema = @schema_name
              and table_name = 'gis_attachment'
              and column_name = 'file_url'
        ),
        'alter table gis_attachment drop column file_url',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.columns
            where table_schema = @schema_name
              and table_name = 'gis_attachment'
              and column_name = 'thumbnail_url'
        ),
        'alter table gis_attachment drop column thumbnail_url',
        'select 1'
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
