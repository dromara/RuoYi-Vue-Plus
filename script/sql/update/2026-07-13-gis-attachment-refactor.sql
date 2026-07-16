-- ----------------------------
-- GIS 标注附件升级为通用附件
-- 适用数据库：MySQL 8
-- ----------------------------

drop procedure if exists migrate_gis_attachment;
delimiter $$

create procedure migrate_gis_attachment()
begin
    if exists (
        select 1
        from gis_marker_attachment a
        left join gis_marker m on m.marker_id = a.marker_id
        where m.marker_id is null or nullif(trim(m.marker_code), '') is null
    ) then
        signal sqlstate '45000'
            set message_text = 'GIS附件升级失败：存在无法关联标注或标注编号为空的数据，请先补齐 gis_marker.marker_code';
    end if;

    rename table gis_marker_attachment to gis_attachment;

    alter table gis_attachment
        add column biz_type varchar(32) null comment '关联业务类型' after attachment_id,
        add column biz_id varchar(128) null comment '关联业务标识，优先使用业务编码' after biz_type,
        add column attachment_type varchar(64) null comment '附件业务类型' after biz_id,
        add column file_extension varchar(32) null comment '文件扩展名' after file_name;

    update gis_attachment a
        inner join gis_marker m on m.marker_id = a.marker_id
    set a.biz_type = 'MARKER',
        a.biz_id = m.marker_code,
        a.attachment_type = 'MARKER_IMAGE',
        a.file_extension = case
            when a.file_name is null or instr(a.file_name, '.') = 0 then ''
            else lower(concat('.', substring_index(a.file_name, '.', -1)))
        end;

    alter table gis_attachment
        drop index idx_gis_marker_attachment_marker_id,
        drop index idx_gis_marker_attachment_oss_id,
        drop index idx_gis_marker_attachment_upload_user,
        drop column marker_id,
        drop column upload_user_id,
        drop column upload_time,
        modify column biz_type varchar(32) not null comment '关联业务类型',
        modify column biz_id varchar(128) not null comment '关联业务标识，优先使用业务编码',
        modify column attachment_type varchar(64) not null comment '附件业务类型',
        add key idx_gis_attachment_biz (biz_type, biz_id, attachment_type),
        add key idx_gis_attachment_oss_id (oss_id),
        comment = 'GIS通用附件表';
end$$

delimiter ;

call migrate_gis_attachment();
drop procedure migrate_gis_attachment;

-- ----------------------------
-- GIS 通用附件权限
-- ----------------------------
delete from sys_role_menu
where menu_id in (
    select menu_id
    from sys_menu
    where perms in (
        'gis:marker:attachment:list',
        'gis:marker:attachment:upload',
        'gis:marker:attachment:download',
        'gis:marker:attachment:remove'
    )
);

delete from sys_menu
where perms in (
    'gis:marker:attachment:list',
    'gis:marker:attachment:upload',
    'gis:marker:attachment:download',
    'gis:marker:attachment:remove',
    'gis:attachment:list',
    'gis:attachment:upload',
    'gis:attachment:download',
    'gis:attachment:remove'
);

insert into sys_menu values(1762500000000000501, '通用附件查询', 2065264435655626754, 91, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000502, '通用附件上传', 2065264435655626754, 92, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:upload', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000503, '通用附件下载', 2065264435655626754, 93, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:download', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000504, '通用附件删除', 2065264435655626754, 94, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- GIS 附件类型字典
-- ----------------------------
delete from sys_dict_data where dict_type = 'gis_attachment_type';
delete from sys_dict_type where dict_type = 'gis_attachment_type';
delete from sys_dict_data where dict_type = 'gis_attachment_biz_type';
delete from sys_dict_type where dict_type = 'gis_attachment_biz_type';

insert into sys_dict_type values(1762510000000000024, 'GIS附件类型', 'gis_attachment_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件类型');
insert into sys_dict_type values(1762510000000000025, 'GIS附件业务类型', 'gis_attachment_biz_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件关联业务类型');

insert into sys_dict_data values(1762520000000000231, 1, '标注图片', 'MARKER_IMAGE', 'gis_attachment_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标注现场图片');
insert into sys_dict_data values(1762520000000000232, 2, '企业附件', 'ENTERPRISE_ATTACHMENT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业业务附件');
insert into sys_dict_data values(1762520000000000233, 3, '设计图纸', 'DESIGN_DRAWING', 'gis_attachment_type', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网或设施设计图纸');
insert into sys_dict_data values(1762520000000000234, 4, '验收报告', 'ACCEPTANCE_REPORT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '工程验收报告');
insert into sys_dict_data values(1762520000000000235, 5, '现场图片', 'SITE_IMAGE', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '现场图片');
insert into sys_dict_data values(1762520000000000236, 6, '内部资料', 'INTERNAL_MATERIAL', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '内部使用资料');
insert into sys_dict_data values(1762520000000000237, 7, '对外文件', 'EXTERNAL_FILE', 'gis_attachment_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '对外提供文件');
insert into sys_dict_data values(1762520000000000238, 8, '其他附件', 'OTHER', 'gis_attachment_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他附件');
insert into sys_dict_data values(1762520000000000241, 1, '企业', 'ENTERPRISE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业');
insert into sys_dict_data values(1762520000000000242, 2, '排口', 'OUTFALL', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000243, 3, '应急池', 'EMERGENCY_POOL', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急池');
insert into sys_dict_data values(1762520000000000244, 4, '河道', 'RIVER', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000245, 5, '水利设施', 'HYDRAULIC_FACILITY', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水利设施');
insert into sys_dict_data values(1762520000000000246, 6, '管网', 'PIPELINE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000247, 7, '管网节点', 'PIPELINE_NODE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点');
insert into sys_dict_data values(1762520000000000248, 8, '监测设备', 'MONITOR_DEVICE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '监测设备');
insert into sys_dict_data values(1762520000000000249, 9, '用户标注点', 'MARKER', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用户标注点');
insert into sys_dict_data values(1762520000000000250, 10, '运维', 'OPERATION_RECORD', 'gis_attachment_biz_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '运维');
