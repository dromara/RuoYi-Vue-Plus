-- ----------------------------
-- GIS 远程控制 Outbox 投递状态字典
-- 与 GisControlOutboxStatusEnum 保持一致：
--   PENDING 待发布 / SENT 已发布 / WAITING_STATE 等待状态确认 /
--   SUCCESS 成功 / FAILED 失败 / TIMEOUT 超时 / CANCELED 撤销
-- 适用数据库：MySQL 8（幂等，可重复执行）
-- ----------------------------

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000160, 'GIS远程控制投递状态', 'gis_control_outbox_status',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS远程控制Outbox投递状态'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_control_outbox_status');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000801, 1, '待发布', 'PENDING', 'gis_control_outbox_status', '', 'warning', 'Y',
       1761000000000000103, 1761100000000000001, sysdate(), '待发布'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'PENDING');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000802, 2, '已发布', 'SENT', 'gis_control_outbox_status', '', 'primary', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '已发布'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'SENT');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000803, 3, '等待状态确认', 'WAITING_STATE', 'gis_control_outbox_status', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '已收到回执，等待设备状态确认'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'WAITING_STATE');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000804, 4, '成功', 'SUCCESS', 'gis_control_outbox_status', '', 'success', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '状态确认成功'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'SUCCESS');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000805, 5, '失败', 'FAILED', 'gis_control_outbox_status', '', 'danger', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '发布或设备执行失败'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'FAILED');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000806, 6, '超时', 'TIMEOUT', 'gis_control_outbox_status', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '发布超时'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'TIMEOUT');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000807, 7, '撤销', 'CANCELED', 'gis_control_outbox_status', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '已撤销'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_control_outbox_status' and dict_value = 'CANCELED');
