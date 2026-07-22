-- GIS预警规则按指标编码匹配调整

alter table gis_warning_rule drop index idx_gis_warning_rule_metric;

alter table gis_warning_rule
    drop column target_type,
    drop column target_id,
    drop column device_type;

alter table gis_warning_rule
    add key idx_gis_warning_rule_metric (metric_code);
