-- GIS历史监测数据导出按钮权限初始化
-- 背景：GisMonitorDataController 新增 POST /gis/monitor-data/history/export 导出接口，
-- 使用 gis:monitorData:export 权限码，菜单 SQL 未初始化对应按钮权限，导致角色管理无法分配。

-- 幂等插入：menu_id 已存在时跳过，不覆盖管理员已做的调整
insert ignore into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, active_menu, ext, create_dept, create_by, create_time, update_by, update_time, remark
)
values (1762500000000000365, '导出历史监测数据', 1762500000000000360, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS历史监测数据导出按钮权限');
