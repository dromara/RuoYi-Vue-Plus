-- GIS控制动作与远程控制指令编码唯一约束

drop procedure if exists validate_gis_control_code_uniqueness;
delimiter $$

create procedure validate_gis_control_code_uniqueness()
begin
    if exists (
        select action_code
        from gis_device_control_action
        where action_code is not null
        group by action_code
        having count(*) > 1
    ) then
        signal sqlstate '45000'
            set message_text = 'GIS控制动作编码升级失败：gis_device_control_action.action_code 存在重复数据，请先清理后再执行唯一索引升级';
    end if;

    if exists (
        select command_code
        from gis_control_command
        where command_code is not null
        group by command_code
        having count(*) > 1
    ) then
        signal sqlstate '45000'
            set message_text = 'GIS远程控制指令编号升级失败：gis_control_command.command_code 存在重复数据，请先清理后再执行唯一索引升级';
    end if;
end$$

delimiter ;

call validate_gis_control_code_uniqueness();
drop procedure validate_gis_control_code_uniqueness;

set @gis_action_unique_exists := (
    select count(1)
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_device_control_action'
      and index_name = 'uk_gis_device_control_action_code'
);
set @gis_action_unique_sql := if(
    @gis_action_unique_exists = 0,
    'alter table gis_device_control_action add unique key uk_gis_device_control_action_code (action_code)',
    'select 1'
);
prepare gis_action_unique_stmt from @gis_action_unique_sql;
execute gis_action_unique_stmt;
deallocate prepare gis_action_unique_stmt;

set @gis_command_unique_exists := (
    select count(1)
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_control_command'
      and index_name = 'uk_gis_control_command_code'
);
set @gis_command_unique_sql := if(
    @gis_command_unique_exists = 0,
    'alter table gis_control_command add unique key uk_gis_control_command_code (command_code)',
    'select 1'
);
prepare gis_command_unique_stmt from @gis_command_unique_sql;
execute gis_command_unique_stmt;
deallocate prepare gis_command_unique_stmt;
