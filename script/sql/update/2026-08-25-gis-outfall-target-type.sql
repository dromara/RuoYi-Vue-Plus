-- GIS排口所属对象类型独立字典：河道、公建、小区、企业。
-- 排口“所属对象类型”不再复用设备绑定对象类型字典，旧“排水户(ENTERPRISE)”统一归并为“企业(COMPANY)”。

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000054, 'GIS排口所属对象类型', 'gis_outfall_target_type',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS排口所属对象类型'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_outfall_target_type');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000056, 1, '河道', 'RIVER', 'gis_outfall_target_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '河道'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_outfall_target_type' and dict_value = 'RIVER');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000057, 2, '公建', 'PUBLIC', 'gis_outfall_target_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '公建'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_outfall_target_type' and dict_value = 'PUBLIC');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000058, 3, '小区', 'RESIDENTIAL', 'gis_outfall_target_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '小区'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_outfall_target_type' and dict_value = 'RESIDENTIAL');
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000059, 4, '企业', 'COMPANY', 'gis_outfall_target_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '企业'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_outfall_target_type' and dict_value = 'COMPANY');

-- 存量数据迁移：旧“排水户(ENTERPRISE)”统一归并为“企业(COMPANY)”，河道(RIVER)编码保持不变。
update gis_outfall
set target_type = 'COMPANY'
where target_type = 'ENTERPRISE';

alter table gis_outfall
    modify column target_type varchar(32) null comment '所属对象类型，参考GIS排口所属对象类型字典：RIVER河道，PUBLIC公建，RESIDENTIAL小区，COMPANY企业';
