package org.dromara.system.service.impl;

import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.github.yulichang.injector.MPJSqlInjector;
import com.github.yulichang.interceptor.MPJInterceptor;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.system.domain.SysMessage;
import org.dromara.system.domain.vo.SysMessageVo;
import org.dromara.system.mapper.SysMessageMapper;
import org.dromara.system.mapper.SysMessageReadMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessageReadIntegrationTest {

    @Test
    void marksOnlyOwnUnreadRecordsAndUpdatesInboxCounts() throws Exception {
        var source = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:messages_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE sys_message (message_id BIGINT PRIMARY KEY, category VARCHAR(20), type VARCHAR(20), source VARCHAR(20), title VARCHAR(100), message VARCHAR(500), content VARCHAR, data_json VARCHAR, path VARCHAR(500), create_dept BIGINT, create_by BIGINT, create_time TIMESTAMP, update_by BIGINT, update_time TIMESTAMP)");
            sql.execute("CREATE TABLE sys_message_read (id BIGINT PRIMARY KEY, message_id BIGINT NOT NULL, user_id BIGINT NOT NULL, category VARCHAR(20) NOT NULL, read_status INT NOT NULL, read_time TIMESTAMP, create_time TIMESTAMP NOT NULL)");
            sql.execute("INSERT INTO sys_message (message_id, category, type, source, create_time) VALUES (1, 'system', 'message', 'backend', CURRENT_TIMESTAMP), (2, 'system', 'message', 'backend', CURRENT_TIMESTAMP)");
            sql.execute("INSERT INTO sys_message_read VALUES (11, 1, 42, 'system', 0, NULL, CURRENT_TIMESTAMP), (12, 1, 43, 'system', 0, NULL, CURRENT_TIMESTAMP), (13, 2, 42, 'system', 0, NULL, CURRENT_TIMESTAMP)");
        }
        var configuration = new MybatisConfiguration();
        configuration.setEnvironment(new Environment("h2", new JdbcTransactionFactory(), source));
        configuration.setMapUnderscoreToCamelCase(true);
        var interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        configuration.addInterceptor(interceptor);
        configuration.addInterceptor(new MPJInterceptor());
        GlobalConfigUtils.setGlobalConfig(configuration, new GlobalConfig().setDbConfig(new GlobalConfig.DbConfig()).setSqlInjector(new MPJSqlInjector()));
        configuration.addMapper(SysMessageMapper.class);
        configuration.addMapper(SysMessageReadMapper.class);
        var factory = new MybatisSqlSessionFactoryBuilder().build(configuration);
        try (var session = factory.openSession(); var spring = mockStatic(SpringUtil.class);
             var mapping = mockStatic(MapstructUtils.class)) {
            mapping.when(() -> MapstructUtils.convert(any(SysMessage.class), eq(SysMessageVo.class)))
                .thenAnswer(call -> {
                    SysMessage entity = call.getArgument(0);
                    var vo = new SysMessageVo();
                    vo.setMessageId(entity.getMessageId());
                    return vo;
                });
            var service = new SysMessageServiceImpl(session.getMapper(SysMessageMapper.class), session.getMapper(SysMessageReadMapper.class), mock(SysUserMapper.class));
            assertEquals(2L, service.queryMessageBox(42L).getSystemCount());
            assertTrue(service.readMessages(42L, List.of(1L, 99L)));
            var firstReadTime = session.getMapper(SysMessageReadMapper.class).selectById(11L).getReadTime();
            assertTrue(service.readMessages(42L, List.of(1L)));
            assertEquals(List.of(2L), service.queryMessageBox(42L).getSystemList().stream().map(SysMessageVo::getMessageId).toList());
            assertEquals(1L, service.queryMessageBox(43L).getSystemCount());
            var read = session.getMapper(SysMessageReadMapper.class).selectById(11L);
            assertEquals(1, read.getReadStatus());
            assertNotNull(read.getReadTime());
            assertEquals(firstReadTime, read.getReadTime());
            assertEquals(0, session.getMapper(SysMessageReadMapper.class).selectById(12L).getReadStatus());
        }
    }
}
