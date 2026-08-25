-- GIS远程控制指令设备与动作编码联合唯一约束
-- 说明：同一设备同一动作编码只允许一条执行指令，同步执行接口按设备SN与动作编码查询唯一指令。

drop procedure if exists validate_gis_control_command_device_action_uniqueness;
delimiter $$

create procedure validate_gis_control_command_device_action_uniqueness()
begin
    if exists (
        select device_id, action_code
        from gis_control_command
        where action_code is not null
        group by device_id, action_code
        having count(*) > 1
    ) then
        signal sqlstate '45000'
            set message_text = 'GIS远程控制指令升级失败：gis_control_command 存在相同设备与动作编码的多条指令，请先清理后再执行唯一索引升级';
    end if;
end$$

delimiter ;

call validate_gis_control_command_device_action_uniqueness();
drop procedure validate_gis_control_command_device_action_uniqueness;

set @gis_command_device_action_unique_exists := (
    select count(1)
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_control_command'
      and index_name = 'uk_gis_control_command_device_action'
);
set @gis_command_device_action_unique_sql := if(
    @gis_command_device_action_unique_exists = 0,
    'alter table gis_control_command add unique key uk_gis_control_command_device_action (device_id, action_code)',
    'select 1'
);
prepare gis_command_device_action_unique_stmt from @gis_command_device_action_unique_sql;
execute gis_command_device_action_unique_stmt;
deallocate prepare gis_command_device_action_unique_stmt;
