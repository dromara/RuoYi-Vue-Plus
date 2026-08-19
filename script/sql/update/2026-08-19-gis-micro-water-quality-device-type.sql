-- 新增微水质仪 GIS 设备类型

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
select 1762520000000000100, 10, '微水质仪', 'MICRO_WATER_QUALITY', 'gis_device_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, '微水质仪'
from dual
where not exists (
    select 1
    from sys_dict_data
    where dict_type = 'gis_device_type'
      and dict_value = 'MICRO_WATER_QUALITY'
);
