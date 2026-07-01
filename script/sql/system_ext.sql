-- ----------------------------
-- 系统扩展：业务编码规则配置
-- ----------------------------

-- ----------------------------
-- 业务编码规则菜单
-- ----------------------------
insert into sys_menu values(1761400000000000124, '业务编码规则', 1761400000000000001, 12, 'business-code-rule', 'system/business-code-rule/index', '', 'N', 'Y', 'C', '0', '0', 'system:businessCodeRule:list', 'number', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '业务编码规则菜单');
insert into sys_menu values(1761400000000001066, '业务编码规则查询', 1761400000000000124, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001067, '业务编码规则新增', 1761400000000000124, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001068, '业务编码规则修改', 1761400000000000124, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001069, '业务编码规则删除', 1761400000000000124, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001070, '业务编码规则导出', 1761400000000000124, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001071, '业务编码规则状态', 1761400000000000124, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:businessCodeRule:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 业务编码段类型字典
-- ----------------------------
insert into sys_dict_type values(1761500000000000070, '业务编码段类型', 'sys_business_code_segment_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '业务编码段类型');

insert into sys_dict_data values(1761600000000000100, 1, '随机码', 'RANDOM', 'sys_business_code_segment_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '随机码');
insert into sys_dict_data values(1761600000000000101, 2, '常量', 'CONSTANT', 'sys_business_code_segment_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '常量');
insert into sys_dict_data values(1761600000000000102, 3, '系统日期', 'SYSTEM_DATE', 'sys_business_code_segment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统日期');
insert into sys_dict_data values(1761600000000000103, 4, '业务对象字段', 'BUSINESS_FIELD', 'sys_business_code_segment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '业务对象字段');
insert into sys_dict_data values(1761600000000000104, 5, '流水号', 'SEQUENCE', 'sys_business_code_segment_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '流水号');

-- ----------------------------
-- 系统业务编码规则表
-- ----------------------------
drop table if exists sys_business_code_rule;
create table sys_business_code_rule
(
    rule_id           bigint       not null comment '规则ID',
    business_type     varchar(64)  not null comment '业务类型',
    rule_code         varchar(64)  not null comment '规则编码',
    rule_name         varchar(128) not null comment '规则名称',
    default_separator varchar(8)   not null default '-' comment '默认段间分隔符',
    show_on_add       char(1)      not null default 'Y' comment '是否新增显示，Y是 N否',
    allow_edit        char(1)      not null default 'Y' comment '是否允许修改，Y是 N否',
    status            char(1)      not null default '0' comment '使用状态，0启用 1禁用',
    remark            varchar(500) null comment '备注',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    del_flag          char(1)      not null default '0' comment '删除标志，0存在 1删除',
    primary key (rule_id),
    unique key uk_sys_business_code_rule_type (business_type),
    unique key uk_sys_business_code_rule_code (rule_code)
) comment = '系统业务编码规则表';

-- ----------------------------
-- 系统业务编码规则段表
-- ----------------------------
drop table if exists sys_business_code_segment;
create table sys_business_code_segment
(
    segment_id       bigint       not null comment '段ID',
    rule_id          bigint       not null comment '规则ID',
    segment_order    int          not null comment '段序号',
    segment_type     varchar(32)  not null comment '段类型',
    cur_separator    varchar(8)   null comment '当前段前分隔符',
    random_length    int          null comment '随机码长度',
    constant_value   varchar(128) null comment '常量值',
    date_format      varchar(32)  null comment '日期格式',
    field_key        varchar(64)  null comment '业务对象字段名',
    sequence_length  int          null comment '流水号长度',
    sequence_start   bigint       null comment '流水号起始值',
    sequence_step    bigint       null comment '流水号步长',
    gap_fill_enabled char(1)      not null default 'N' comment '是否断号补偿，Y是 N否',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    primary key (segment_id),
    key idx_sys_business_code_segment_rule_id (rule_id)
) comment = '系统业务编码规则段表';

-- ----------------------------
-- 系统业务编码流水状态表
-- ----------------------------
drop table if exists sys_business_code_sequence;
create table sys_business_code_sequence
(
    sequence_id   bigint      not null comment '流水状态ID',
    rule_id       bigint      not null comment '规则ID',
    sequence_key  varchar(64) not null default 'DEFAULT' comment '流水维度键',
    current_value bigint      not null comment '当前流水值',
    create_time   datetime    null comment '创建时间',
    update_time   datetime    null comment '更新时间',
    primary key (sequence_id),
    unique key uk_sys_business_code_sequence_rule_key (rule_id, sequence_key)
) comment = '系统业务编码流水状态表';

-- ----------------------------
-- 系统业务编码断号池表
-- ----------------------------
drop table if exists sys_business_code_sequence_gap;
create table sys_business_code_sequence_gap
(
    gap_id         bigint      not null comment '断号ID',
    rule_id        bigint      not null comment '规则ID',
    sequence_key   varchar(64) not null default 'DEFAULT' comment '流水维度键',
    sequence_value bigint      not null comment '可补偿流水值',
    create_time    datetime    null comment '创建时间',
    primary key (gap_id),
    unique key uk_sys_business_code_gap_value (rule_id, sequence_key, sequence_value),
    key idx_sys_business_code_gap_rule_key (rule_id, sequence_key, sequence_value)
) comment = '系统业务编码断号池表';

-- ----------------------------
-- 表单编辑锁菜单
-- ----------------------------
insert into sys_menu values(1761400000000002200, '表单编辑锁', 1761400000000000002, 8, 'form-lock', 'monitor/form-lock/index', '', 'N', 'Y', 'C', '0', '0', 'system:form-lock:list', 'lock-keyhole', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '表单编辑锁菜单');
insert into sys_menu values(1761400000000002201, '表单编辑锁查询', 1761400000000002200, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000002202, '表单编辑锁踢出', 1761400000000002200, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:kick', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000002203, '表单编辑锁清理', 1761400000000002200, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:clean', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 表单编辑锁表
-- ----------------------------
create table sys_form_lock (
    lock_id              bigint          not null                   comment '编辑锁ID',
    lock_key             varchar(200)    not null                   comment '编辑锁唯一键',
    biz_type             varchar(100)    not null                   comment '业务类型',
    biz_id               varchar(100)    not null                   comment '业务ID',
    biz_name             varchar(200)    default ''                 comment '业务名称',
    owner_user_id        bigint          not null                   comment '持锁用户ID',
    owner_user_name      varchar(50)     default ''                 comment '持锁用户账号',
    owner_nick_name      varchar(50)     default ''                 comment '持锁用户昵称',
    owner_dept_id        bigint          null                       comment '持锁部门ID',
    owner_dept_name      varchar(100)    default ''                 comment '持锁部门名称',
    owner_token          varchar(1000)    not null                   comment '持锁会话Token',
    client_key           varchar(32)     default ''                 comment '客户端标识',
    ipaddr               varchar(128)    default ''                 comment 'IP地址',
    browser              varchar(50)     default ''                 comment '浏览器',
    os                   varchar(50)     default ''                 comment '操作系统',
    status               varchar(20)     default 'ACTIVE'           comment '状态',
    locked_time          datetime        not null                   comment '加锁时间',
    last_heartbeat_time  datetime        not null                   comment '最近心跳时间',
    expire_time          datetime        not null                   comment '过期时间',
    create_dept          bigint          null                       comment '创建部门',
    create_by            bigint          null                       comment '创建者',
    create_time          datetime        null                       comment '创建时间',
    update_by            bigint          null                       comment '更新者',
    update_time          datetime        null                       comment '更新时间',
    remark               varchar(500)    default null               comment '备注',
    primary key (lock_id),
    unique key uk_sys_form_lock_key (lock_key),
    key idx_sys_form_lock_owner (owner_user_id),
    key idx_sys_form_lock_expire (expire_time),
    key idx_sys_form_lock_biz (biz_type, biz_id)
) engine=innodb comment = '表单编辑锁表';
