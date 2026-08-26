-- ----------------------------
-- GIS 管网埋深拆分：埋设深度改为起点埋深 + 终点埋深
-- 适用数据库：MySQL 8
-- 已确认无需保留历史 buried_depth 数据，直接删除旧列。
-- ----------------------------

set @gis_pipeline_has_start_burial_depth := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline'
      and column_name = 'start_burial_depth'
);
set @gis_pipeline_add_start_burial_depth := if(
    @gis_pipeline_has_start_burial_depth = 0,
    'alter table gis_pipeline add column start_burial_depth double null comment ''起点埋深'' after pipe_material',
    'select 1'
);
prepare stmt from @gis_pipeline_add_start_burial_depth;
execute stmt;
deallocate prepare stmt;

set @gis_pipeline_has_end_burial_depth := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline'
      and column_name = 'end_burial_depth'
);
set @gis_pipeline_add_end_burial_depth := if(
    @gis_pipeline_has_end_burial_depth = 0,
    'alter table gis_pipeline add column end_burial_depth double null comment ''终点埋深'' after start_burial_depth',
    'select 1'
);
prepare stmt from @gis_pipeline_add_end_burial_depth;
execute stmt;
deallocate prepare stmt;

set @gis_pipeline_has_buried_depth := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline'
      and column_name = 'buried_depth'
);
set @gis_pipeline_drop_buried_depth := if(
    @gis_pipeline_has_buried_depth = 1,
    'alter table gis_pipeline drop column buried_depth',
    'select 1'
);
prepare stmt from @gis_pipeline_drop_buried_depth;
execute stmt;
deallocate prepare stmt;
