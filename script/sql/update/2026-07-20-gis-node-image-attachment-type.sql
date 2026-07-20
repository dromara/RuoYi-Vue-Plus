-- ----------------------------
-- GIS 节点详情与图片附件类型
-- 适用数据库：MySQL 8
-- ----------------------------

set @schema_name = database();

set @sql = (
    select if(
        exists (
            select 1
            from information_schema.columns
            where table_schema = @schema_name
              and table_name = 'gis_pipeline_node'
              and column_name = 'construction_date'
        ),
        'select 1',
        'alter table gis_pipeline_node add column construction_date date null comment ''建设时间'' after ground_elevation'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

delete from sys_dict_data
where dict_type = 'gis_attachment_type'
  and dict_value = 'NODE_IMAGE';

insert into sys_dict_data values(1762520000000000239, 6, '节点图片', 'NODE_IMAGE', 'gis_attachment_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点现场图片');
