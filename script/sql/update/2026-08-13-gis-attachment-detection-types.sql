-- GIS 附件类型调整：新增检测视频、检测图片、检测报告，移除内部资料。
-- 适用数据库：MySQL 8

delete from sys_dict_data
where dict_type = 'gis_attachment_type'
  and dict_value = 'INTERNAL_MATERIAL';

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, update_by, update_time, remark)
select 1762520000000000522, 6, '检测视频', 'DETECTION_VIDEO', 'gis_attachment_type', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测视频'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_attachment_type' and dict_value = 'DETECTION_VIDEO');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, update_by, update_time, remark)
select 1762520000000000523, 7, '检测图片', 'DETECTION_IMAGE', 'gis_attachment_type', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测图片'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_attachment_type' and dict_value = 'DETECTION_IMAGE');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, update_by, update_time, remark)
select 1762520000000000524, 8, '检测报告', 'DETECTION_REPORT', 'gis_attachment_type', '', 'success', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测报告'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_attachment_type' and dict_value = 'DETECTION_REPORT');
