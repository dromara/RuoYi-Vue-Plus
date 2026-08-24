-- GIS 排水户类型字段升级。
set @enterprise_type_exists := (
    select count(*)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_enterprise'
      and column_name = 'enterprise_type'
);
set @add_enterprise_type_sql := if(
    @enterprise_type_exists = 0,
    'alter table gis_enterprise add column enterprise_type varchar(32) not null default ''COMPANY'' comment ''排水户类型，COMPANY公司，RESIDENTIAL小区，PUBLIC公建'' after enterprise_name',
    'select 1'
);
prepare add_enterprise_type_stmt from @add_enterprise_type_sql;
execute add_enterprise_type_stmt;
deallocate prepare add_enterprise_type_stmt;

update gis_enterprise
set enterprise_type = coalesce(nullif(trim(enterprise_type), ''), 'COMPANY')
where enterprise_type is null or trim(enterprise_type) = '';

update sys_menu
set menu_name = '排水户管理', remark = 'GIS排水户管理菜单'
where menu_id = 1762500000000000110;
update sys_menu set menu_name = '排水户查询' where menu_id = 1762500000000000111;
update sys_menu set menu_name = '排水户新增' where menu_id = 1762500000000000112;
update sys_menu set menu_name = '排水户修改' where menu_id = 1762500000000000113;
update sys_menu set menu_name = '排水户状态' where menu_id = 1762500000000000114;
update sys_menu set menu_name = '排水户删除' where menu_id = 1762500000000000115;
update sys_menu set menu_name = '排水户导入' where menu_id = 1762500000000000116;
update sys_menu set menu_name = '排水户导出' where menu_id = 1762500000000000117;

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000053, 'GIS排水户类型', 'gis_enterprise_type',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS排水户类型'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_enterprise_type');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000053, 1, '公司', 'COMPANY', 'gis_enterprise_type', '', 'default', 'Y',
       1761000000000000103, 1761100000000000001, sysdate(), '公司排水户'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_enterprise_type' and dict_value = 'COMPANY');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000054, 2, '小区', 'RESIDENTIAL', 'gis_enterprise_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '小区排水户'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_enterprise_type' and dict_value = 'RESIDENTIAL');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000055, 3, '公建', 'PUBLIC', 'gis_enterprise_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '公建排水户'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_enterprise_type' and dict_value = 'PUBLIC');
