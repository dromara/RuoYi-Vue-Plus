-- GIS排口新增“节点编号”必填字段；存量数据先以空串占位，后续编辑时补填。
set @outfall_node_code_exists := (
    select count(*)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_outfall'
      and column_name = 'outfall_node_code'
);
set @add_outfall_node_code_sql := if(
    @outfall_node_code_exists = 0,
    'alter table gis_outfall add column outfall_node_code varchar(64) not null default '''' comment ''节点编号'' after outfall_name',
    'select 1'
);
prepare add_outfall_node_code_stmt from @add_outfall_node_code_sql;
execute add_outfall_node_code_stmt;
deallocate prepare add_outfall_node_code_stmt;
