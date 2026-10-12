-- ----------------------------
-- 水质报警规则引擎：表结构增量与字典取值
-- 适用数据库：MySQL 8
--
-- 设计见 openspec/changes/add-water-quality-warning-engine/
--
-- 本脚本只做**附加性**变更（建表、加列、加字典取值），不改动任何既有业务数据，
-- 因此可在引擎部署前先行执行。规则的启停与 11 条规则的种子数据在
-- 2026-09-15-gis-water-quality-warning-rules.sql 中，那份脚本会停用既有的
-- cod_continuous_rising / conductivity_continuous_rising，属于行为变更，
-- 应与引擎一同上线。
--
-- 脚本可重复执行：建表用 create table if not exists，加列与加字典均先查
-- information_schema，全部走「判重 + prepare/execute」的既有幂等范式。
--
-- ⚠️ 重要前提：gis_warning_rule / gis_warning_record 的建表语句**不在** script/sql/ 中
--    （只出现在 docs/requirements/ 与 docs/superpowers/plans/ 的文档里）。
--    因此本脚本对 gis_warning_rule 的加列操作**先判断表是否存在**，
--    不假设基础脚本可重放，也不会在有数据的表上做任何重建。
--
-- ⚠️ 反向语义：gis_warning_rule.enabled 与 status 都是 0=启用、1=停用。
--
-- ⚠️ 执行后必须刷新字典缓存（DELETE /system/dict/type/refreshCache），
--    并让前端整页刷新——Redis 的 sys_dict 是永不过期的 hash，
--    且前端另有 pinia useDictStore 缓存。

set @schema_name = database();

-- ----------------------------
-- 1. 水质自适应阈值表
--    按「一设备一指标一条当前有效阈值」维护，每次重算覆盖并推进 next_calc_time
-- ----------------------------
create table if not exists gis_water_quality_threshold (
    threshold_id   bigint       not null comment '阈值ID',
    device_id      bigint       not null comment '设备ID',
    device_code    varchar(64)           default null comment '设备编码，冗余便于排查',
    metric_code    varchar(64)  not null comment '指标编码',
    window_start   datetime              default null comment '取样窗口开始时刻',
    window_end     datetime              default null comment '取样窗口结束时刻',
    sample_count   int                   default null comment '进入统计的有效样本数',
    calc_time      datetime              default null comment '本次计算时刻',
    next_calc_time datetime              default null comment '下次重算时刻',
    calc_status    varchar(32)           default null comment '派生状态：OK/INSUFFICIENT/OUT_OF_RANGE',
    calc_mode      varchar(32)           default null comment '计算方式：AUTOMATIC 自动 / MANUAL 手动',
    lower_mode     double                default null comment '85%众数区间下界 L_mode',
    upper_mode     double                default null comment '85%众数区间上界 U_mode',
    epsilon        double                default null comment '容差',
    upper_normal   double                default null comment '日常上界 U_normal',
    upper_abnormal double                default null comment '异常上界 U_abnormal',
    median_value   double                default null comment '阈值样本中位数',
    mad_value      double                default null comment '阈值样本中位数绝对偏差',
    sigma_value    double                default null comment '由MAD换算的标准差 sigma',
    p95_value      double                default null comment '阈值样本P95，仅电导率使用',
    t2             double                default null comment '二级阈值 T2',
    remark         varchar(500)          default null comment '备注',
    create_dept    bigint                default null comment '创建部门',
    create_by      bigint                default null comment '创建者',
    create_time    datetime              default null comment '创建时间',
    update_by      bigint                default null comment '更新者',
    update_time    datetime              default null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (threshold_id),
    unique key uk_gis_wq_threshold_device_metric (device_id, metric_code),
    key idx_gis_wq_threshold_metric (metric_code),
    key idx_gis_wq_threshold_next_calc (next_calc_time)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='水质自适应阈值表';

-- ----------------------------
-- 2. 水质报警状态机表
--    唯一键同时承担并发保护：先按唯一键 upsert 状态，再据状态产出报警
-- ----------------------------
create table if not exists gis_water_quality_warning_state (
    state_id           bigint      not null comment '状态ID',
    device_id          bigint      not null comment '设备ID',
    metric_code        varchar(64) not null comment '指标编码',
    state_key          varchar(32) not null comment '状态键，取条件类型取值',
    state              varchar(32)          default null comment '当前阶段',
    rise_count         int                  default null comment '连续上涨次数',
    confirm_count      int                  default null comment '阈值窗口内连续达标点数',
    recover_count      int                  default null comment '连续满足恢复条件的点数',
    last_point_time    datetime             default null comment '上一个已评估采样点的时刻',
    segment_start_time datetime             default null comment '当前连续段的起点时刻',
    last_point_value   double               default null comment '上一个已评估采样点的数值（避免使用 last_value：MySQL 8 保留字）',
    last_eval_time     datetime             default null comment '最近一次评估时刻',
    open_warning_id    bigint               default null comment '当前未闭环的预警记录ID',
    remark             varchar(500)         default null comment '备注',
    create_dept        bigint               default null comment '创建部门',
    create_by          bigint               default null comment '创建者',
    create_time        datetime             default null comment '创建时间',
    update_by          bigint               default null comment '更新者',
    update_time        datetime             default null comment '更新时间',
    del_flag           char(1)     not null default '0' comment '删除标志，0存在，1删除',
    primary key (state_id),
    unique key uk_gis_wq_state_device_metric_key (device_id, metric_code, state_key),
    key idx_gis_wq_state_key (state_key)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='水质报警状态机表';

-- ----------------------------
-- 3. gis_water_quality_warning_state 去掉 flat_count
--    实现期决策：确认累计与恢复累计各一个计数器就够，不需要为「连续不再上涨」单开一列。
--    该表是本变更新建的，此段只对早于本决策执行过脚本的库生效，新库由上面的建表语句直接不带该列。
-- ----------------------------
set @sql = (
    select if(
        exists (
            select 1 from information_schema.columns
            where table_schema = @schema_name and table_name = 'gis_water_quality_warning_state'
              and column_name = 'flat_count'
        ),
        'alter table gis_water_quality_warning_state drop column flat_count',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

-- ----------------------------
-- 4. gis_warning_rule 扩展三列
--    confirm_points / recover_points / threshold_multiplier 对存量行为 NULL，
--    引擎按《水质报警规则》总表的默认值兜底，不抛异常
-- ----------------------------

set @sql = (
    select if(
        exists (
            select 1 from information_schema.tables
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
        )
        and not exists (
            select 1 from information_schema.columns
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
              and column_name = 'confirm_points'
        ),
        'alter table gis_warning_rule add column confirm_points int null comment ''确认所需连续点数，空则取条件类型默认值'' after rise_value',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1 from information_schema.tables
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
        )
        and not exists (
            select 1 from information_schema.columns
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
              and column_name = 'recover_points'
        ),
        'alter table gis_warning_rule add column recover_points int null comment ''恢复所需连续点数，空则取条件类型默认值'' after confirm_points',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
    select if(
        exists (
            select 1 from information_schema.tables
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
        )
        and not exists (
            select 1 from information_schema.columns
            where table_schema = @schema_name and table_name = 'gis_warning_rule'
              and column_name = 'threshold_multiplier'
        ),
        'alter table gis_warning_rule add column threshold_multiplier double null comment ''倍数型阈值，空则按条件类型默认倍数取'' after recover_points',
        'select 1'
    )
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

-- ----------------------------
-- 5. 字典取值
--    sys_dict_data 没有 del_flag 列，不要照搬业务表的过滤条件。
--    幂等按 (dict_type, dict_value) 判重，不按 dict_code。
-- ----------------------------

-- 5.1 预警条件类型新增 6 条
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782001, 10, '水位异常', 'WATER_LEVEL_ABNORMAL', 'gis_warning_condition_type', '', 'danger', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       'COD 与电导率同时贴底，优先于设备异常与其他水质报警（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'WATER_LEVEL_ABNORMAL'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782002, 11, '指标设备异常', 'DEVICE_VALUE_ABNORMAL', 'gis_warning_condition_type', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '贴底率、连续同值、超异常上界或孤立尖峰（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'DEVICE_VALUE_ABNORMAL'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782003, 12, '三级严重超标', 'SEVERE_EXCEED', 'gis_warning_condition_type', '', 'danger', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       'COD 超过固定阈值，或电导率超过 T2 的 1.3 倍，当前点立即触发（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'SEVERE_EXCEED'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782004, 13, '二级破阈', 'LEVEL2_BREACH', 'gis_warning_condition_type', '', 'warning', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '先形成持续上涨风险，且阈值窗口成立（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'LEVEL2_BREACH'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782005, 14, '持续上涨风险', 'RISING_RISK', 'gis_warning_condition_type', '', 'primary', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '连续上涨且位于同一连续段、不设最小涨幅。注意与「连续上升」不同：后者按持续时间窗口判定并设最小总升幅（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'RISING_RISK'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782006, 15, '超阈值报警', 'DIRECT_BREACH', 'gis_warning_condition_type', '', 'danger', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '未先形成持续上涨风险，直接达到阈值窗口（水质规则引擎）'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_condition_type' and dict_value = 'DIRECT_BREACH'
);

-- 5.2 预警状态新增自动恢复终态
--     刻意不复用 CLOSED：CLOSED 是人工关闭的结果，且会写 gis_warning_process_record
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782007, 6, '自动恢复', 'AUTO_RECOVERED', 'gis_warning_status', '', 'success', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '由水质规则引擎在恢复条件满足时自动流转，非人工处置'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_status' and dict_value = 'AUTO_RECOVERED'
);

-- 5.3 预警状态新增「已过期」终态
--     ⚠️ dict_code 取 ...011 而非紧邻的 ...008：该 ID 段不是本字典类型独占的，
--        ...008 ~ ...010 已被 gis_water_quality_threshold_status 占用（实测踩到——
--        取 ...008 会与已有字典主键冲突，语句静默不生效，字典数保持不变）。
--     周期重置的专用终态：与人工关闭（CLOSED）、引擎自动恢复（AUTO_RECOVERED）并列，
--     让关单来源一眼可辨，不必靠 close_time 猜测。
--     它是系统时间行为，因此不写 gis_warning_process_record。
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782011, 7, '已过期', 'EXPIRED', 'gis_warning_status', '', 'info', 'N',
       1761000000000000103, 1761100000000000001, sysdate(),
       '系统按重置周期关闭的专用终态，非人工处置'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_status' and dict_value = 'EXPIRED'
);

-- ----------------------------
-- 6. 算法口径参数表
--
-- 为什么单独建表：规则文档里的标定值（85% 覆盖率、30 天周期、8 点回看、75% 贴底率、
-- 5/25 分钟连续性等）在试运行阶段几乎一定会被调整。固化在代码里意味着每次调参都要
-- 改代码、重编译、重启；放进表里改完刷新缓存即生效。
--
-- 作用域约定：metric_code = '*' 表示全局参数；否则为按指标参数，键在应用侧拼成
-- 「指标编码.参数键」。刻意用字面量 '*' 而不是 NULL——MySQL 唯一索引把多个 NULL
-- 视为互不相同，用 NULL 会让全局作用域失去唯一约束，可以插出重复的全局参数。
--
-- ⚠️ 应用侧对「表里没有的键」回落代码默认值，因此本表可以打补丁式增补；
--    但反过来，表中取值必须与 GisWaterQualityAlgorithmParams 的默认值清单保持一致，
--    否则界面上「是否已改」的标记会失真（由 GisWaterQualityWarningParamPolicyTest 守住）。
-- ----------------------------
create table if not exists gis_water_quality_warning_param (
    param_id    bigint       not null comment '参数ID',
    metric_code varchar(64)  not null default '*' comment '指标编码，* 表示全局',
    param_key   varchar(64)  not null comment '参数键',
    param_name  varchar(128) not null comment '参数中文名',
    param_value varchar(64)  not null comment '参数值',
    value_type  varchar(16)  not null default 'DOUBLE' comment '值类型：DOUBLE/INT',
    remark      varchar(500)          default null comment '备注',
    create_dept bigint                default null comment '创建部门',
    create_by   bigint                default null comment '创建者',
    create_time datetime              default null comment '创建时间',
    update_by   bigint                default null comment '更新者',
    update_time datetime              default null comment '更新时间',
    del_flag    char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (param_id),
    unique key uk_gis_wq_param_scope_key (metric_code, param_key)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='水质报警算法口径参数表';

-- 6.1 全局参数
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783001, '*', 'mode_window_ratio', '众数区间覆盖率', '0.85', 'DOUBLE',
       '取最小宽度窗口覆盖的样本比例，对应文档的 85% 众数区间'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'mode_window_ratio');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783002, '*', 'mad_to_sigma', 'MAD 到标准差的一致性系数', '1.4826', 'DOUBLE',
       '数学常量：把中位数绝对偏差换算为标准差的一致性系数，正常不应修改'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'mad_to_sigma');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783003, '*', 'sigma_multiplier', '阈值的中位数标准差倍数', '3', 'DOUBLE',
       'T2 = median + 该倍数 × σ'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'sigma_multiplier');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783004, '*', 'tolerance_ratio', '容差的窗口宽度比例', '0.05', 'DOUBLE',
       'ε = max(容差下限, 该比例 × 窗口宽度)'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'tolerance_ratio');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783005, '*', 'abnormal_upper_multiplier', '异常上界相对日常上界的倍数', '2', 'DOUBLE',
       'U_abnormal = 该倍数 × U_normal'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'abnormal_upper_multiplier');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783006, '*', 'min_threshold_sample_count', '支撑阈值统计的最小有效样本数', '20', 'INT',
       '低于该值不产出阈值（保守不报警），阈值表记 INSUFFICIENT'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'min_threshold_sample_count');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783007, '*', 'threshold_refresh_period_days', '阈值重算周期（天）', '30', 'INT',
       '写入阈值的 next_calc_time；期间阈值保持固定，不随采样点滚动'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'threshold_refresh_period_days');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783008, '*', 'threshold_sample_window_days', '阈值取样窗口长度（天）', '30', 'INT',
       '每次重算只读取该长度内的数据'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'threshold_sample_window_days');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783009, '*', 'device_abnormal_lookback', '设备异常回看点数量', '8', 'INT',
       '「最近 N 点贴底率」与「N 个连续点数值完全相同」两条判据的回看点'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'device_abnormal_lookback');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783010, '*', 'device_abnormal_bottom_ratio', '设备异常贴底率阈值', '0.75', 'DOUBLE',
       '回看窗口内贴底点占比不低于该值即判设备异常'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'device_abnormal_bottom_ratio');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783011, '*', 'spike_multiplier', '尖峰判据倍数', '3', 'DOUBLE',
       'x_t > 该倍数 × max(x_t-1, x_t+1)'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'spike_multiplier');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783012, '*', 'spike_neighbor_diff_ratio', '尖峰判据邻点差异比例', '0.3', 'DOUBLE',
       '|x_t+1 - x_t-1| < 该比例 × x_t，两个子条件同时满足才判孤立尖峰'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'spike_neighbor_diff_ratio');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783013, '*', 'continuity_min_minutes', '时间连续性下界（分钟）', '5', 'INT',
       '相邻采样点间隔小于该值即断段。必须不大于上界，否则任何间隔都不同段、整套报警静默失效'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'continuity_min_minutes');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783014, '*', 'continuity_max_minutes', '时间连续性上界（分钟）', '25', 'INT',
       '相邻采样点间隔大于该值即断段。采集间隔若调整，该值需同步复核'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'continuity_max_minutes');

-- 追加于全局组末尾：param_id 取该组下一个空位，避免为保持文件内顺序而重编号
-- （param_id 是主键，重编号会让既有环境的「是否已改」标记失据）。
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783022, '*', 'device_abnormal_silence_minutes', '设备异常静默窗口（分钟）', '30', 'INT',
       '判为设备异常的时刻起算，窗口内该指标其余报警一律不参与；窗口内出现不超日常上界且非设备异常的点即刻解除。不得超过评估上下文窗口'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'device_abnormal_silence_minutes');

-- 6.1.1 重置周期（小时）
--
-- ⚠️ 语义是【周期长度】而非「每日时刻」：
--     24 → 每日 00:00 重置；12 → 每日 00:00 与 12:00；48 → 隔日 00:00。
--     边界锚定 00:00 的等间隔网格，按固定基准日 2026-01-01 展开（见 GisWarningResetPeriodSupport）。
-- ⚠️ 48 及以上这类跨天周期，重置日由基准日唯一确定，不随本参数被修改而平移。
-- ⚠️ 非 24 的因数或倍数（如 5、36）时，重置时刻会逐周期轮转出不同钟点
--     （例：5 小时 → … 04:00、09:00、14:00、19:00、次日 00:00），属等间隔网格的固有结果。
-- ⚠️ 周期越小，未闭环报警被「已过期」关闭得越频繁。
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783023, '*', 'reset_interval_hours', '重置周期（小时）', '24', 'INT',
       '统计口径的重置周期：24=每日 00:00；12=每日 00:00 与 12:00；48=隔日 00:00。边界按固定基准日 2026-01-01 展开；非 24 的因数或倍数时重置时刻会逐周期轮转；周期越小未闭环报警被关闭越频繁'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'reset_interval_hours');

-- 6.2 COD 参数
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783015, 'COD', 'tolerance_floor', '容差下限', '0.1', 'DOUBLE',
       'ε 的下限，避免窗口过窄时容差退化'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 'tolerance_floor');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783016, 'COD', 'bottom_upper', '贴底上界', '0.1', 'DOUBLE',
       'x <= 该值判为贴底，本点不参与水质报警'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 'bottom_upper');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783017, 'COD', 'over_range', '量程上界', '499', 'DOUBLE',
       'x >= 该值判为超量程，判为设备异常'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 'over_range');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783018, 'COD', 't2_lower_bound', '阈值物理下界', '0.1', 'DOUBLE',
       'T2 不落在物理范围内时不产出阈值'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 't2_lower_bound');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783019, 'COD', 't2_upper_bound', '阈值物理上界', '499', 'DOUBLE',
       'T2 不落在物理范围内时不产出阈值'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 't2_upper_bound');

-- 6.3 电导率参数
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783020, 'CONDUCTIVITY', 'tolerance_floor', '容差下限', '1.0', 'DOUBLE',
       'ε 的下限，电导率的量级远大于 COD，因此下限也更大'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'CONDUCTIVITY' and param_key = 'tolerance_floor');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783021, 'CONDUCTIVITY', 'bottom_value', '贴底取值', '0', 'DOUBLE',
       'x 等于该值判为贴底，本点不参与水质报警'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'CONDUCTIVITY' and param_key = 'bottom_value');

-- 6.4 阈值统计的剔除下界（2026-10-12 新增）
--     业务口径：电导率低于 100、COD 低于 0.1 的样本不纳入阈值计算。
--     该口径只作用于阈值统计，不改动预警评估链路的有效值/设备异常判定。
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783024, 'COD', 'threshold_exclude_lower_bound', '阈值剔除下界', '0.1', 'DOUBLE',
       '低于该值的样本不纳入阈值统计（COD 低于 0.1）'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'COD' and param_key = 'threshold_exclude_lower_bound');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783025, 'CONDUCTIVITY', 'threshold_exclude_lower_bound', '阈值剔除下界', '100', 'DOUBLE',
       '低于该值的样本不纳入阈值统计（电导率低于 100）'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = 'CONDUCTIVITY' and param_key = 'threshold_exclude_lower_bound');

-- 6.5 手动计算的容量上限（2026-10-12 新增）
--     走算法参数表而非 application.yml，可在算法参数页动态调整、改后即生效。
insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783026, '*', 'manual_calc_max_devices', '手动计算最大设备数', '100', 'INT',
       '单次手动计算允许的最大设备数，超过直接拒绝'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'manual_calc_max_devices');

insert into gis_water_quality_warning_param
    (param_id, metric_code, param_key, param_name, param_value, value_type, remark)
select 2089535733654783027, '*', 'manual_calc_max_window_days', '手动计算最大跨度(天)', '365', 'INT',
       '单次手动计算允许的最大时间跨度（天），超过直接拒绝'
from dual where not exists (
    select 1 from gis_water_quality_warning_param where metric_code = '*' and param_key = 'manual_calc_max_window_days');
