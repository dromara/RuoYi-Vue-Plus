-- ----------------------------
-- GIS 菜单调整：删除关联数据目录，排口/应急池/水利设施/节点管理并入基础数据
-- ----------------------------

-- 排口、应急池、水利设施、节点管理挂到基础数据目录下，排序顺延（基础数据原有子项 1-6）
update sys_menu set parent_id = 1762500000000000100, order_num = 7 where menu_id = 1762500000000000210;
update sys_menu set parent_id = 1762500000000000100, order_num = 8 where menu_id = 1762500000000000220;
update sys_menu set parent_id = 1762500000000000100, order_num = 9 where menu_id = 1762500000000000230;
update sys_menu set parent_id = 1762500000000000100, order_num = 10 where menu_id = 1762500000000000240;

-- 删除关联数据目录及其角色关联
delete from sys_role_menu where menu_id = 1762500000000000200;
delete from sys_menu where menu_id = 1762500000000000200;

-- 同级目录排序前移，消除空位
update sys_menu set order_num = 3 where menu_id = 1762500000000000300;
update sys_menu set order_num = 4 where menu_id = 1762500000000000400;
