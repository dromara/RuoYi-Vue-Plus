-- RuoYi-Plus 6.1.0 -> 6.2.0 Warm-Flow 2.1.1 -> 2.1.3
-- Warm-Flow 2.1.1 -> 2.1.3
ALTER TABLE flow_user ADD seq_no int NULL;
ALTER TABLE flow_node ADD cooperate_type nvarchar(20) NULL;
