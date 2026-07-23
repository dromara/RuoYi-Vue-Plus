-- GIS园区部门树接口权限

delete from sys_role_menu where menu_id = 1762500000000000505;
delete from sys_menu where menu_id = 1762500000000000505;

insert into sys_menu values(1762500000000000505, 'GIS园区树查询', 2065264435655626754, 95, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:dept:tree', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
