-- GIS远程控制指令菜单移动到设备管理目录

update sys_menu
set parent_id = 1762500000000000300,
    order_num = 9
where menu_id = 1762500000000000540
  and path = 'control-command';

update sys_menu
set order_num = 10
where menu_id = 1762500000000000610
  and path = 'mqtt-topic-rule'
  and parent_id = 1762500000000000300;
