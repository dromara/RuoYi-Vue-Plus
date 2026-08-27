-- GIS 排水户等级字段升级：一般/重点排水户在排水户基础信息和表内维护。
-- 1. gis_enterprise 新增 drainage_user_level 字段（NORMAL 一般，KEY 重点）；
-- 2. 新增字典 gis_drainage_user_level：一般(NORMAL)、重点(KEY)；
-- 3. 存量排水户等级默认 NORMAL（一般）。

-- 1. 新增排水户等级字段（幂等）
set @drainage_user_level_exists := (
    select count(*)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_enterprise'
      and column_name = 'drainage_user_level'
);
set @add_drainage_user_level_sql := if(
    @drainage_user_level_exists = 0,
    'alter table gis_enterprise add column drainage_user_level varchar(32) not null default ''NORMAL'' comment ''排水户等级，NORMAL一般，KEY重点'' after enterprise_type',
    'select 1'
);
prepare add_drainage_user_level_stmt from @add_drainage_user_level_sql;
execute add_drainage_user_level_stmt;
deallocate prepare add_drainage_user_level_stmt;

-- 2. 存量数据兜底：空值统一为一般排水户
update gis_enterprise
set drainage_user_level = 'NORMAL'
where drainage_user_level is null or trim(drainage_user_level) = '';

-- 3. 新增字典类型（幂等）
insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000300, 'GIS排水户等级', 'gis_drainage_user_level',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS排水户等级'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_drainage_user_level');

-- 4. 新增字典数据（幂等）：一般 / 重点
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000300, 1, '一般', 'NORMAL', 'gis_drainage_user_level', '', 'default', 'Y',
       1761000000000000103, 1761100000000000001, sysdate(), '一般排水户'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_drainage_user_level' and dict_value = 'NORMAL');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000301, 2, '重点', 'KEY', 'gis_drainage_user_level', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '重点排水户'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_drainage_user_level' and dict_value = 'KEY');
