-- ----------------------------
-- GIS 通用要素运维记录重构
-- 适用数据库：MySQL 8
-- ----------------------------

create table if not exists gis_operation_record
(
    record_id          bigint        not null comment '运维记录ID',
    biz_type           varchar(32)   not null comment 'GIS要素类型',
    biz_id             bigint        not null comment 'GIS要素ID',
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
    key idx_gis_operation_record_biz (biz_type, biz_id),
    key idx_gis_operation_record_time (operation_time)
) comment = 'GIS要素运维记录表';

insert into gis_operation_record (
    record_id, biz_type, biz_id, operation_time, operation_content,
    operation_unit, principal, remark, create_dept, create_by,
    create_time, update_by, update_time, del_flag
)
select p.record_id, 'PIPELINE', p.pipeline_id, p.operation_time, p.operation_content,
       p.operation_unit, p.principal, p.remark, p.create_dept, p.create_by,
       p.create_time, p.update_by, p.update_time, p.del_flag
from gis_pipeline_operation_record p
where not exists (
    select 1
    from gis_operation_record r
    where r.record_id = p.record_id
);

update sys_menu
set menu_name = '运维记录查询',
    perms = 'gis:operationRecord:list',
    update_time = sysdate()
where menu_id = 1762500000000000138;

update sys_menu
set menu_name = '运维记录新增',
    perms = 'gis:operationRecord:add',
    update_time = sysdate()
where menu_id = 1762500000000000139;

update sys_menu
set menu_name = '运维记录删除',
    perms = 'gis:operationRecord:remove',
    update_time = sysdate()
where menu_id = 1762500000000001409;

select count(*) as source_operation_record_count
from gis_pipeline_operation_record;

select count(*) as migrated_pipeline_operation_record_count
from gis_operation_record
where biz_type = 'PIPELINE';

select count(*) as missing_operation_record_count
from gis_pipeline_operation_record p
where not exists (
    select 1
    from gis_operation_record r
    where r.record_id = p.record_id
      and r.biz_type = 'PIPELINE'
      and r.biz_id = p.pipeline_id
);
