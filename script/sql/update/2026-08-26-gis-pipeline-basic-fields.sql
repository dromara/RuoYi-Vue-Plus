-- ----------------------------
-- GIS 管网与节点基础信息字段补充
-- 适用数据库：MySQL 8
-- 管线节点新增：归属信息、材质、井室类型、是否满水、探测单位、探测日期，节点类型增加“三通井”；
-- 管网新增：归属信息、施工方式。
-- 增量脚本幂等：列按 information_schema.columns 判重，字典按 dict_type + dict_value 判重。
-- ----------------------------

-- 1. gis_pipeline_node 新增列
set @gis_pipeline_node_has_owner_type := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'owner_type'
);
set @gis_pipeline_node_add_owner_type := if(
    @gis_pipeline_node_has_owner_type = 0,
    'alter table gis_pipeline_node add column owner_type varchar(32) null comment ''归属信息'' after node_type',
    'select 1'
);
prepare gis_pipeline_node_add_owner_type_stmt from @gis_pipeline_node_add_owner_type;
execute gis_pipeline_node_add_owner_type_stmt;
deallocate prepare gis_pipeline_node_add_owner_type_stmt;

set @gis_pipeline_node_has_material := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'material'
);
set @gis_pipeline_node_add_material := if(
    @gis_pipeline_node_has_material = 0,
    'alter table gis_pipeline_node add column material varchar(64) null comment ''材质'' after pipe_diameter',
    'select 1'
);
prepare gis_pipeline_node_add_material_stmt from @gis_pipeline_node_add_material;
execute gis_pipeline_node_add_material_stmt;
deallocate prepare gis_pipeline_node_add_material_stmt;

set @gis_pipeline_node_has_chamber_type := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'chamber_type'
);
set @gis_pipeline_node_add_chamber_type := if(
    @gis_pipeline_node_has_chamber_type = 0,
    'alter table gis_pipeline_node add column chamber_type varchar(32) null comment ''井室类型'' after chamber_size',
    'select 1'
);
prepare gis_pipeline_node_add_chamber_type_stmt from @gis_pipeline_node_add_chamber_type;
execute gis_pipeline_node_add_chamber_type_stmt;
deallocate prepare gis_pipeline_node_add_chamber_type_stmt;

set @gis_pipeline_node_has_full_water := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'full_water'
);
set @gis_pipeline_node_add_full_water := if(
    @gis_pipeline_node_has_full_water = 0,
    'alter table gis_pipeline_node add column full_water varchar(32) null comment ''是否满水'' after construction_date',
    'select 1'
);
prepare gis_pipeline_node_add_full_water_stmt from @gis_pipeline_node_add_full_water;
execute gis_pipeline_node_add_full_water_stmt;
deallocate prepare gis_pipeline_node_add_full_water_stmt;

set @gis_pipeline_node_has_survey_unit := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'survey_unit'
);
set @gis_pipeline_node_add_survey_unit := if(
    @gis_pipeline_node_has_survey_unit = 0,
    'alter table gis_pipeline_node add column survey_unit varchar(128) null comment ''探测单位'' after full_water',
    'select 1'
);
prepare gis_pipeline_node_add_survey_unit_stmt from @gis_pipeline_node_add_survey_unit;
execute gis_pipeline_node_add_survey_unit_stmt;
deallocate prepare gis_pipeline_node_add_survey_unit_stmt;

set @gis_pipeline_node_has_survey_date := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline_node'
      and column_name = 'survey_date'
);
set @gis_pipeline_node_add_survey_date := if(
    @gis_pipeline_node_has_survey_date = 0,
    'alter table gis_pipeline_node add column survey_date date null comment ''探测日期'' after survey_unit',
    'select 1'
);
prepare gis_pipeline_node_add_survey_date_stmt from @gis_pipeline_node_add_survey_date;
execute gis_pipeline_node_add_survey_date_stmt;
deallocate prepare gis_pipeline_node_add_survey_date_stmt;

-- 2. gis_pipeline 新增列
set @gis_pipeline_has_owner_type := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline'
      and column_name = 'owner_type'
);
set @gis_pipeline_add_owner_type := if(
    @gis_pipeline_has_owner_type = 0,
    'alter table gis_pipeline add column owner_type varchar(32) null comment ''归属信息'' after pipeline_type',
    'select 1'
);
prepare gis_pipeline_add_owner_type_stmt from @gis_pipeline_add_owner_type;
execute gis_pipeline_add_owner_type_stmt;
deallocate prepare gis_pipeline_add_owner_type_stmt;

set @gis_pipeline_has_construction_method := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_pipeline'
      and column_name = 'construction_method'
);
set @gis_pipeline_add_construction_method := if(
    @gis_pipeline_has_construction_method = 0,
    'alter table gis_pipeline add column construction_method varchar(32) null comment ''施工方式'' after acceptance_date',
    'select 1'
);
prepare gis_pipeline_add_construction_method_stmt from @gis_pipeline_add_construction_method;
execute gis_pipeline_add_construction_method_stmt;
deallocate prepare gis_pipeline_add_construction_method_stmt;

-- 3. 字典类型
insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000056, 'GIS归属信息', 'gis_pipeline_owner_type',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS管网与节点归属信息'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_pipeline_owner_type');

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000057, 'GIS井室类型', 'gis_pipeline_chamber_type',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS管线节点井室类型'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_pipeline_chamber_type');

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000058, 'GIS是否满水', 'gis_pipeline_full_water',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS管线节点是否满水'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_pipeline_full_water');

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000059, 'GIS施工方式', 'gis_pipeline_construction_method',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS管网施工方式'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_pipeline_construction_method');

-- 4. 字典数据
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000701, 1, '市政', 'MUNICIPAL', 'gis_pipeline_owner_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '市政归属'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_owner_type' and dict_value = 'MUNICIPAL');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000711, 1, '三通井', 'THREE_WAY_WELL', 'gis_pipeline_chamber_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '三通井'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_chamber_type' and dict_value = 'THREE_WAY_WELL');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000721, 1, '满水', 'FULL', 'gis_pipeline_full_water', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '满水'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_full_water' and dict_value = 'FULL');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000722, 2, '不满水', 'NOT_FULL', 'gis_pipeline_full_water', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '不满水'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_full_water' and dict_value = 'NOT_FULL');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000731, 1, '明挖', 'OPEN_CUT', 'gis_pipeline_construction_method', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '明挖施工'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_construction_method' and dict_value = 'OPEN_CUT');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000732, 2, '顶管', 'PIPE_JACKING', 'gis_pipeline_construction_method', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '顶管施工'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_construction_method' and dict_value = 'PIPE_JACKING');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000733, 3, '拖拉管', 'DIRECTIONAL_DRILLING', 'gis_pipeline_construction_method', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '拖拉管施工'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_construction_method' and dict_value = 'DIRECTIONAL_DRILLING');

-- 5. 节点类型增加“三通井”，并顺延“其他/管网端点”排序
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000086, 4, '三通井', 'THREE_WAY_WELL', 'gis_pipeline_node_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '三通井'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_node_type' and dict_value = 'THREE_WAY_WELL');

update sys_dict_data
set dict_sort = 5
where dict_type = 'gis_pipeline_node_type' and dict_value = 'OTHER' and dict_sort = 4;

update sys_dict_data
set dict_sort = 6
where dict_type = 'gis_pipeline_node_type' and dict_value = 'PIPELINE_ENDPOINT' and dict_sort = 5;
