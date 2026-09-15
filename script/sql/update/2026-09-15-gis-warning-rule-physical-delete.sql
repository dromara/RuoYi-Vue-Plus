-- ----------------------------
-- 预警规则改为物理删除
-- 适用数据库：MySQL 8
--
-- 背景：gis_warning_rule 的唯一键 uk_gis_warning_rule_code(rule_code) 不含 del_flag。
-- 逻辑删除只是把行置为 del_flag = '1'，规则编号会被永久占住，同编号规则再也建不出来；
-- 而规则编号（如 wq_cod_direct_breach）是判定链、报警记录与运维沟通共用的标识，
-- 不该因为一次误删就永久失效。因此规则改为**物理删除**：
-- 实体 GisWarningRule 上的 @TableLogic 已注释，deleteByIds 直接发 DELETE。
--
-- 本脚本只做一件事：把历史上被逻辑删除的行真正删掉。
-- 少了这一步，去掉 @TableLogic 后这些 del_flag = '1' 的行会在列表与判定链里「复活」——
-- 这是把逻辑删除改成物理删除时最容易漏的一步，且只在运行期暴露。
--
-- del_flag 列保留（默认 '0'，与 gis_river / gis_enterprise 的处理一致），不再参与任何语义。
--
-- 幂等：delete 语句天然可重复执行；执行前先判断表与列是否存在，
-- 全部走「判重 + prepare/execute」的既有幂等范式。

set @schema_name = database();

set @sql = (
    select if(
        exists (
            select 1 from information_schema.tables
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
        )
        and exists (
            select 1 from information_schema.columns
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
              and column_name = 'del_flag'
        ),
        'delete from gis_warning_rule where del_flag = ''1''',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;
