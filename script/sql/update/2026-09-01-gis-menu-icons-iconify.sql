-- ----------------------------
-- GIS 菜单图标调整：为设备管理、日志审计、监测预警子菜单及地图弹窗模拟补充 Iconify 图标
-- ----------------------------

-- 设备管理子菜单
update sys_menu set icon = 'mdi:devices' where menu_id = 1762500000000000310;
update sys_menu set icon = 'mdi:link-variant' where menu_id = 1762500000000000320;
update sys_menu set icon = 'mdi:access-point-network' where menu_id = 1762500000000000330;
update sys_menu set icon = 'mdi:chart-areaspline' where menu_id = 1762500000000000340;
update sys_menu set icon = 'mdi:clock-start' where menu_id = 1762500000000000350;
update sys_menu set icon = 'mdi:chart-line' where menu_id = 1762500000000000360;
update sys_menu set icon = 'mdi:file-document-outline' where menu_id = 1762500000000000380;
update sys_menu set icon = 'mdi:tune-variant' where menu_id = 1762500000000000600;
update sys_menu set icon = 'mdi:remote' where menu_id = 1762500000000000540;
update sys_menu set icon = 'mdi:routes' where menu_id = 1762500000000000610;

-- 日志审计子菜单
update sys_menu set icon = 'mdi:tray-arrow-up' where menu_id = 1762500000000000410;
update sys_menu set icon = 'mdi:tray-arrow-down' where menu_id = 1762500000000000420;
update sys_menu set icon = 'mdi:file-document-edit-outline' where menu_id = 1762500000000000430;

-- 监测预警子菜单
update sys_menu set icon = 'mdi:shield-alert-outline' where menu_id = 1762500000000000510;
update sys_menu set icon = 'mdi:bell-ring' where menu_id = 1762500000000000520;
update sys_menu set icon = 'mdi:cctv' where menu_id = 1762500000000000530;
update sys_menu set icon = 'mdi:view-dashboard-outline' where menu_id = 1762500000000000550;

-- 地图弹窗模拟
update sys_menu set icon = 'mdi:map-marker-radius' where menu_id = 1762500000000010060;
