-- RuoYi-Plus 6.1.0 -> 6.2.0 Warm-Flow 2.1.1 -> 2.1.3
-- Warm-Flow 2.1.1 -> 2.1.3
ALTER TABLE flow_user ADD COLUMN seq_no int4 NULL;
COMMENT ON COLUMN flow_user.seq_no IS '办理顺序号（同一任务内从 0 递增；顺序会签用，其余协作方式不参与逻辑）';
ALTER TABLE flow_node ADD COLUMN cooperate_type varchar(20) NULL;
COMMENT ON COLUMN flow_node.cooperate_type IS '多人审批办理顺序（parallel并行 sequence顺序）';
