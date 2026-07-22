-- GIS监测设备增加位置描述字段

alter table gis_monitor_device
    add column address varchar(255) null comment '位置描述' after install_date;
