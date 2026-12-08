-- 消息已读功能升级（SQL Server）：仅用于包含 send_user_ids 的存量库，升级期间停止消息写入。
-- 历史广播按当前正常用户展开，定向消息按现存未删除用户展开，均视为未读；空创建时间使用升级时间。
-- 迁移记录使用负数 ID，避免与应用生成的正数 ID 冲突；新库使用 sqlserver_ry_vue.sql。
CREATE TABLE sys_message_read (
    id bigint NOT NULL PRIMARY KEY,
    message_id bigint NOT NULL,
    user_id bigint NOT NULL,
    category nvarchar(20) NOT NULL,
    read_status tinyint NOT NULL DEFAULT (0),
    read_time datetime2(7) NULL,
    create_time datetime2(7) NOT NULL,
    CONSTRAINT uk_message_read UNIQUE (message_id, user_id)
)
GO
CREATE INDEX idx_message_read_box ON sys_message_read(user_id, category, read_status, create_time, message_id)
GO
INSERT INTO sys_message_read (id, message_id, user_id, category, read_status, create_time)
SELECT -ROW_NUMBER() OVER (ORDER BY m.message_id, u.user_id), m.message_id, u.user_id,
       m.category, 0, COALESCE(m.create_time, SYSDATETIME())
FROM sys_message m JOIN sys_user u ON u.del_flag = '0'
    AND ((m.send_user_ids = '0' AND u.status = '0')
         OR (m.send_user_ids <> '0' AND CHARINDEX(',' + CONVERT(varchar(20), u.user_id) + ',', ',' + m.send_user_ids + ',') > 0))
GO
-- 删除该列之前先移除其默认约束及扩展属性。
DECLARE @constraint_name sysname;
SELECT @constraint_name = dc.name FROM sys.default_constraints dc
JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id = OBJECT_ID('dbo.sys_message') AND c.name = 'send_user_ids';
IF @constraint_name IS NOT NULL
    EXEC ('ALTER TABLE dbo.sys_message DROP CONSTRAINT ' + QUOTENAME(@constraint_name));
IF EXISTS (SELECT 1 FROM sys.extended_properties WHERE major_id = OBJECT_ID('dbo.sys_message')
    AND minor_id = COLUMNPROPERTY(OBJECT_ID('dbo.sys_message'), 'send_user_ids', 'ColumnId') AND name = 'MS_Description')
    EXEC sys.sp_dropextendedproperty @name = N'MS_Description', @level0type = N'SCHEMA', @level0name = N'dbo',
        @level1type = N'TABLE', @level1name = N'sys_message', @level2type = N'COLUMN', @level2name = N'send_user_ids';
ALTER TABLE dbo.sys_message DROP COLUMN send_user_ids
GO
