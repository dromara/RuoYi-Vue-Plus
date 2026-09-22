-- ----------------------------
-- 预警记录「触发值」回归首次触发值，新增「最新值」列
-- 适用数据库：MySQL 8
--
-- 背景：水质报警引擎在报警期间逐点调用 refreshOpenWarning，会把 metric_value
--     改写成最近一次的读数（见 GisWaterQualityWarningServiceImpl#refreshOpenWarning）。
--     后果是列表页「触发值」显示的其实是末次读数，会出现「触发值 678、二级阈值 T2=714」
--     这类自相矛盾的行——678 低于阈值，根本不构成触发条件。
--     首次触发值只保留在 warning_content 正文里（写入时渲染的快照，之后不再改写）。
--
-- 本次调整：
--   1) 语义收口：metric_value 只写一次，恒为首次触发值，报警期间不再改写；
--   2) 新增 latest_metric_value 承载「报警期间最近一次读数」，供列表独立展示；
--   3) 回填存量：从 warning_content 解析首次值写回 metric_value，
--      并把当前的（被覆盖的）值挪到 latest_metric_value，避免信息丢失。
--
-- 回填口径：
--   · 只处理 trigger_count > 1 的行（未被刷新过的行 metric_value 本就是首次值）；
--   · 仅当正文可解析出数字、且与 metric_value 不同 时才改写，避免无谓更新；
--   · 正文「监测值：」后可能跟「，二级阈值…」或「」或「大于…」，统一取到第一个
--     逗号或字符串末尾，再用正则抽出数字部分。
--
-- 幂等：加列前判存在；回填仅作用于「正文值 ≠ metric_value」的行，
--      修好之后两者相等，条件不成立，结果稳定。
--
-- ⚠️ 护栏**不能**写成 `latest_metric_value is null`：线上若仍有旧版本进程在跑，
--    它每个扫描周期都会再把 metric_value 覆盖成末次读数（见下方「滚动覆盖」说明），
--    此时该列已非空，护栏会把需要修复的行一并挡掉，表现为「脚本跑了但没修好」。
--    改用「与正文不等」后，旧进程每覆盖一次、脚本就能再修一次，是自愈的。
-- ----------------------------

-- 1. 新增「最新值」列（幂等）
set @col_exists = (
    select count(*) from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_warning_record'
      and column_name = 'latest_metric_value'
);
set @ddl = if(@col_exists = 0,
    'alter table gis_warning_record add column latest_metric_value varchar(128) null comment ''最新值（报警期间最近一次的读数）'' after metric_value',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

-- 2. 回填存量：把被覆盖的末次值挪到 latest_metric_value，
--    并把正文里的首次触发值写回 metric_value
update gis_warning_record
set latest_metric_value = metric_value,
    metric_value = cast(
        regexp_substr(
            substring_index(substring_index(warning_content, '监测值：', -1), '，', 1),
            '[0-9]+(\\.[0-9]+)?'
        ) as char
    )
where trigger_count > 1
  and warning_content like '%监测值：%'
  and regexp_substr(
        substring_index(substring_index(warning_content, '监测值：', -1), '，', 1),
        '[0-9]+(\\.[0-9]+)?'
      ) is not null
  and cast(
        regexp_substr(
            substring_index(substring_index(warning_content, '监测值：', -1), '，', 1),
            '[0-9]+(\\.[0-9]+)?'
        ) as char
      ) collate utf8mb4_general_ci
      <> metric_value collate utf8mb4_general_ci;

-- ⚠️ 部署顺序：本脚本要在**新版本进程重启之前或之后**都能安全执行，但
--    若执行时旧版本进程仍在运行，它会在下一个扫描周期再次覆盖 PENDING 行的
--    metric_value；因此重启新版本后需**再跑一遍本脚本**做最终对齐。
--    重启后新逻辑不再改写 metric_value，脚本即可一次跑平。
--
-- 3. 未被刷新过的记录：它从未收到过后续点，最新值即首次触发值
update gis_warning_record
set latest_metric_value = metric_value
where latest_metric_value is null;

-- 4. 校验：回填后应无「正文值与触发值不一致」的行
--    （正文里的数字即首次触发值，metric_value 应与之相等）
--
--    ⚠️ 只校验含「监测值：」的行：旧引擎规则（cod_continuous_rising 等）的模板是
--    「2小时内监测值由X持续升高」，其 X 同样是首次值，但字面串是「监测值由」而非
--    「监测值：」。若不限定字面串，substring_index 会抓空、正则退回抓到「总升幅」
--    一类的后继数字，产出 3 条假告警（实测：23.67/76.11/79.72 三条）。
select
    count(*)                                                            as 被刷新过的记录数,
    sum(latest_metric_value is not null)                                as 回填出最新值,
    sum(cast(regexp_substr(
                substring_index(substring_index(warning_content, '监测值：', -1), '，', 1),
                '[0-9]+(\\.[0-9]+)?') as char) collate utf8mb4_general_ci
            <> metric_value collate utf8mb4_general_ci)                 as 正文与触发值仍不一致
from gis_warning_record
where trigger_count > 1
  and warning_content like '%监测值：%';
