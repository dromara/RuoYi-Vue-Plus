-- RuoYi-Plus 6.1.0 -> 6.2.0 Warm-Flow 2.1.1 -> 2.1.3
-- Warm-Flow 2.1.1 -> 2.1.3
ALTER TABLE FLOW_USER ADD (SEQ_NO NUMBER(10));
COMMENT ON COLUMN FLOW_USER.SEQ_NO IS '办理顺序号（同一任务内从 0 递增；顺序会签用，其余协作方式不参与逻辑）';
ALTER TABLE FLOW_NODE ADD (COOPERATE_TYPE VARCHAR2(20));
COMMENT ON COLUMN FLOW_NODE.COOPERATE_TYPE IS '多人审批办理顺序（parallel并行 sequence顺序）';
