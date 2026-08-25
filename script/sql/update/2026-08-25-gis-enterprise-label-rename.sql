-- GIS 企业更名为排水户：统一剩余字典显示标签。
-- 排口管理“所属对象类型”、应急池“归属类型”、附件业务类型/附件类型、标注点“可见范围”等仍显示“企业”，
-- 一并调整为“排水户”口径。字典值（dict_value）保持不变，仅更新显示标签与备注。

update sys_dict_data
set dict_label = '排水户', remark = '排水户'
where dict_type = 'gis_device_bind_target_type' and dict_value = 'ENTERPRISE';

update sys_dict_data
set dict_label = '排水户', remark = '排水户应急池'
where dict_type = 'gis_emergency_pool_owner_type' and dict_value = 'ENTERPRISE';

update sys_dict_data
set dict_label = '排水户附件', remark = '排水户业务附件'
where dict_type = 'gis_attachment_type' and dict_value = 'ENTERPRISE_ATTACHMENT';

update sys_dict_data
set dict_label = '排水户', remark = '排水户'
where dict_type = 'gis_attachment_biz_type' and dict_value = 'ENTERPRISE';

update sys_dict_data
set dict_label = '同排水户用户可见', remark = '同排水户用户可见'
where dict_type = 'gis_marker_visibility_scope' and dict_value = 'ENTERPRISE';
