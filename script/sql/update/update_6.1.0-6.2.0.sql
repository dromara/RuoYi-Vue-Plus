-- ============================================================
-- 消息已读功能升级脚本（MySQL）
-- 仅用于已存在 sys_message.send_user_ids 的存量库；新库使用 ry_vue.sql。
-- 升级期间停止消息写入。历史广播按升级时正常用户展开，定向消息按现存未删除用户展开；历史消息均视为未读。
-- 无创建时间的历史消息使用升级时间。迁移主键使用负数，避免与应用生成的正数 ID 冲突。
-- ============================================================
CREATE TABLE sys_message_read (
    id bigint(20) NOT NULL COMMENT '接收记录ID',
    message_id bigint(20) NOT NULL COMMENT '消息ID',
    user_id bigint(20) NOT NULL COMMENT '接收用户ID',
    category varchar(20) NOT NULL COMMENT '消息分类',
    read_status tinyint NOT NULL DEFAULT 0 COMMENT '阅读状态：0未读，1已读',
    read_time datetime DEFAULT NULL COMMENT '首次阅读时间',
    create_time datetime NOT NULL COMMENT '消息创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_read (message_id, user_id),
    KEY idx_message_read_box (user_id, category, read_status, create_time, message_id)
) ENGINE=InnoDB COMMENT='消息接收记录表';

INSERT INTO sys_message_read (id, message_id, user_id, category, read_status, create_time)
SELECT -CAST(ROW_NUMBER() OVER (ORDER BY m.message_id, u.user_id) AS SIGNED), m.message_id, u.user_id,
       m.category, 0, COALESCE(m.create_time, CURRENT_TIMESTAMP)
FROM sys_message m JOIN sys_user u ON u.del_flag = '0'
    AND ((m.send_user_ids = '0' AND u.status = '0')
         OR (m.send_user_ids <> '0' AND FIND_IN_SET(u.user_id, m.send_user_ids) > 0));

ALTER TABLE sys_message DROP COLUMN send_user_ids;
