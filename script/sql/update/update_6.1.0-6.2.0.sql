-- RuoYi-Plus 6.1.0 -> 6.2.0 Warm-Flow 2.1.1 -> 2.1.3
-- ============================================================
-- Warm-Flow 2.1.2 MySQL 增量升级脚本
-- 适用：从 2.1.1（或更早）升级到 2.1.2。
-- 变更：flow_user 新增顺序号；flow_node 新增多人审批办理顺序。
-- ============================================================

-- ---- 顺序会签：办理人显式顺序 ----
ALTER TABLE `flow_user`
    ADD COLUMN `seq_no` int DEFAULT NULL COMMENT '办理顺序号（同一任务内从 0 递增；顺序会签用，其余协作方式不参与逻辑）' AFTER `associated`;

-- ---- 多人审批：完成规则与办理顺序拆分 ----
ALTER TABLE `flow_node`
    ADD COLUMN `cooperate_type` varchar(20) DEFAULT NULL COMMENT '多人审批办理顺序（parallel并行 sequence顺序）' AFTER `node_ratio`;

-- 不回填存量数据：旧任务不是顺序会签，无需生成顺序号；
-- 旧节点 cooperate_type 为空时默认为并行，历史 node_ratio 的 @@sequence 后缀仍由运行时兼容读取。
