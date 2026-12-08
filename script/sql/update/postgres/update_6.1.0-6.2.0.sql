-- 消息已读功能升级（PostgreSQL）：仅用于包含 send_user_ids 的存量库，升级期间停止消息写入。
-- 历史广播按当前正常用户展开，定向消息按现存未删除用户展开，均视为未读；空创建时间使用升级时间。
-- 迁移记录使用负数 ID，避免与应用生成的正数 ID 冲突；新库使用 postgres_ry_vue.sql。
CREATE TABLE sys_message_read (
    id bigint PRIMARY KEY,
    message_id bigint NOT NULL,
    user_id bigint NOT NULL,
    category varchar(20) NOT NULL,
    read_status smallint NOT NULL DEFAULT 0,
    read_time timestamp,
    create_time timestamp NOT NULL,
    CONSTRAINT uk_message_read UNIQUE (message_id, user_id)
);
CREATE INDEX idx_message_read_box ON sys_message_read (user_id, category, read_status, create_time, message_id);
COMMENT ON TABLE sys_message_read IS '消息接收记录表';
COMMENT ON COLUMN sys_message_read.read_status IS '阅读状态：0未读，1已读';

INSERT INTO sys_message_read (id, message_id, user_id, category, read_status, create_time)
SELECT -ROW_NUMBER() OVER (ORDER BY m.message_id, u.user_id), m.message_id, u.user_id,
       m.category, 0, COALESCE(m.create_time, CURRENT_TIMESTAMP)
FROM sys_message m JOIN sys_user u ON u.del_flag = '0'
    AND ((m.send_user_ids = '0' AND u.status = '0')
         OR (m.send_user_ids <> '0' AND u.user_id::text = ANY(string_to_array(m.send_user_ids, ','))));

ALTER TABLE sys_message DROP COLUMN send_user_ids;
