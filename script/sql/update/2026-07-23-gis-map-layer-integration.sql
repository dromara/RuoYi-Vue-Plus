-- GIS旧地图图层配置下线与图层偏好收藏迁移

drop table if exists gis_map_layer_config;
drop table if exists gis_map_favorite;

delete from sys_role_menu where menu_id in (
    1762500000000000012,
    1762500000000000013,
    1762500000000000161,
    1762500000000000162,
    1762500000000000163,
    1762500000000000164
);
delete from sys_menu where menu_id in (
    1762500000000000012,
    1762500000000000013,
    1762500000000000161,
    1762500000000000162,
    1762500000000000163,
    1762500000000000164
);

insert into sys_menu values(1762500000000000161, '图层查询', 1762500000000000100, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000162, '图层偏好保存', 1762500000000000100, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:preference', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000164, '图层发布', 1762500000000000100, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:publish', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu
select 1762500000000010060, '地图弹窗模拟', 2065264435655626754, 6, 'map-popup-simulator', 'gisControl/map-popup-simulator/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'map', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS地图弹窗模拟页面'
where not exists (select 1 from sys_menu where menu_id = 1762500000000010060);
