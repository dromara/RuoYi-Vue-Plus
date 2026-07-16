-- ----------------------------
-- GIS 附件业务类型与运维现场图片
-- 适用数据库：MySQL 8
-- ----------------------------

-- 附件类型：移除 OPERATION_RECORD，新增 SITE_IMAGE。
update sys_dict_type
set dict_name = 'GIS附件类型',
    remark = 'GIS通用附件类型'
where dict_type = 'gis_attachment_type';

delete from sys_dict_data
where dict_type = 'gis_attachment_type'
  and dict_value in ('OPERATION_RECORD', 'SITE_IMAGE');

insert into sys_dict_data values(1762520000000000235, 5, '现场图片', 'SITE_IMAGE', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '现场图片');

-- 附件业务类型：GIS 对象 + 运维记录。
delete from sys_dict_data where dict_type = 'gis_attachment_biz_type';
delete from sys_dict_type where dict_type = 'gis_attachment_biz_type';

insert into sys_dict_type values(1762510000000000025, 'GIS附件业务类型', 'gis_attachment_biz_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件关联业务类型');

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

-- 旧实现曾写入：biz_type=PIPELINE、biz_id=管网编号、attachment_type=OPERATION_RECORD。
-- 只有当管网编号能唯一对应一条运维记录时，才自动迁移到真实 record_id，避免同一管网多条运维记录时错绑。
update gis_attachment a
join (
    select p.pipeline_code, min(r.record_id) as record_id, count(*) as record_count
    from gis_pipeline_operation_record r
    join gis_pipeline p on p.pipeline_id = r.pipeline_id
    where r.del_flag = '0'
    group by p.pipeline_code
    having count(*) = 1
) m on m.pipeline_code = a.biz_id
set a.biz_type = 'OPERATION_RECORD',
    a.biz_id = cast(m.record_id as char),
    a.attachment_type = 'SITE_IMAGE'
where a.biz_type = 'PIPELINE'
  and a.attachment_type = 'OPERATION_RECORD';

-- 无法唯一反推 record_id 的历史数据不自动改业务归属，仅移除废弃附件类型值。
update gis_attachment
set attachment_type = 'SITE_IMAGE'
where attachment_type = 'OPERATION_RECORD';
