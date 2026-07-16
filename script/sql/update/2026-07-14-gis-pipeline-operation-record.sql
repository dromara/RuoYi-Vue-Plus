-- ----------------------------
-- GIS 管网运维记录
-- 适用数据库：MySQL 8
-- ----------------------------

create table if not exists gis_pipeline_operation_record
(
    record_id          bigint        not null comment '运维记录ID',
    pipeline_id        bigint        not null comment '管网ID',
    operation_time     datetime      not null comment '运维时间',
    operation_content  varchar(1000) not null comment '运维内容',
    operation_unit     varchar(128)  null comment '运维单位',
    principal          varchar(64)   null comment '负责人',
    remark             varchar(500)  null comment '备注',
    create_dept        bigint        null comment '创建部门',
    create_by          bigint        null comment '创建者',
    create_time        datetime      null comment '创建时间',
    update_by          bigint        null comment '更新者',
    update_time        datetime      null comment '更新时间',
    del_flag           char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (record_id),
    key idx_gis_pipeline_operation_record_pipeline_id (pipeline_id),
    key idx_gis_pipeline_operation_record_time (operation_time)
) comment = 'GIS管网运维记录表';

set @schema_name = database();

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.columns
            where table_schema = @schema_name
              and table_name = 'gis_pipeline_operation_record'
              and column_name = 'site_image_oss_ids'
        ),
        'alter table gis_pipeline_operation_record drop column site_image_oss_ids',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

delete from sys_role_menu
where menu_id in (
    select menu_id
    from sys_menu
    where perms in (
        'gis:pipeline:operationRecord:list',
        'gis:pipeline:operationRecord:add',
        'gis:pipeline:operationRecord:remove'
    )
);

delete from sys_menu
where perms in (
    'gis:pipeline:operationRecord:list',
    'gis:pipeline:operationRecord:add',
    'gis:pipeline:operationRecord:remove'
);

insert into sys_menu values(1762500000000000138, '管网运维记录查询', 1762500000000000130, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:operationRecord:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000139, '管网运维记录新增', 1762500000000000130, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:operationRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000001409, '管网运维记录删除', 1762500000000000130, 10, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:operationRecord:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
