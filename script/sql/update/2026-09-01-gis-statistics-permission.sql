-- GIS数据统计接口按钮权限初始化
-- 背景：GisStatisticsController 全部统计接口使用 gis:statistics:query 权限码，
-- 但菜单 SQL 未初始化对应按钮权限，导致角色管理无法分配、非管理员账号调用统计接口报无权限。

-- 幂等插入：menu_id 已存在时跳过，不覆盖管理员已做的调整
insert ignore into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, active_menu, ext, create_dept, create_by, create_time, update_by, update_time, remark
)
values (1762500000000000506, 'GIS数据统计查询', 2065264435655626754, 96, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:statistics:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS数据统计接口按钮权限，供大屏统计面板使用');
