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
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.system.domain.SysMessage;
import org.dromara.system.domain.SysMessageToSysMessageVoMapperImpl;
import org.dromara.system.domain.bo.SysMessageQueryBo;
import org.dromara.system.domain.vo.SysMessageVo;
import org.dromara.system.mapper.SysMessageMapper;
import org.dromara.system.mapper.SysMessageReadMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessageReadIntegrationTest {

    @Test
    void marksOnlyOwnUnreadRecordsAndUpdatesInboxCounts() throws Exception {
        var source = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:messages_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = source.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE sys_message (message_id BIGINT PRIMARY KEY, category VARCHAR(20), type VARCHAR(20), source VARCHAR(20), title VARCHAR(100), message VARCHAR(500), content CLOB, data_json CLOB, path VARCHAR(500), create_dept BIGINT, create_by BIGINT, create_time TIMESTAMP, update_by BIGINT, update_time TIMESTAMP)");
            sql.execute("CREATE TABLE sys_message_read (id BIGINT PRIMARY KEY, message_id BIGINT NOT NULL, user_id BIGINT NOT NULL, category VARCHAR(20) NOT NULL, read_status INT NOT NULL, read_time TIMESTAMP, create_time TIMESTAMP NOT NULL)");
            sql.execute("INSERT INTO sys_message (message_id, category, type, source, title, content, data_json, path, create_time) VALUES (1, 'system', 'message', 'backend', 'one', '消息正文', '{\"key\":\"value\"}', '/detail', CURRENT_TIMESTAMP), (2, 'system', 'message', 'backend', 'two', NULL, NULL, NULL, CURRENT_TIMESTAMP), (3, 'notice', 'notice', 'backend', 'three', NULL, NULL, NULL, CURRENT_TIMESTAMP)");
            sql.execute("INSERT INTO sys_message_read VALUES (11, 1, 42, 'system', 0, NULL, CURRENT_TIMESTAMP), (12, 1, 43, 'system', 0, NULL, CURRENT_TIMESTAMP), (13, 2, 42, 'system', 0, NULL, CURRENT_TIMESTAMP), (14, 3, 42, 'notice', 0, NULL, CURRENT_TIMESTAMP)");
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
            spring.when(() -> SpringUtil.getBean(JsonMapper.class)).thenReturn(JsonMapper.builder().build());
            var converter = new SysMessageToSysMessageVoMapperImpl();
            mapping.when(() -> MapstructUtils.convert(any(SysMessage.class), eq(SysMessageVo.class)))
                .thenAnswer(call -> converter.convert(call.<SysMessage>getArgument(0)));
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

            var query = new SysMessageQueryBo();
            query.setCategory("system");
            query.setReadStatus(0);
            var page = new PageQuery(1, 1);
            var unreadPage = service.queryPageList(42L, query, page);
            assertEquals(1L, unreadPage.getTotal());
            assertEquals(2L, ((List<SysMessageVo>) unreadPage.getRows()).getFirst().getMessageId());
            assertEquals(0, ((List<SysMessageVo>) unreadPage.getRows()).getFirst().getReadStatus());

            query.setReadStatus(1);
            var readPage = service.queryPageList(42L, query, new PageQuery(10, 1));
            assertEquals(1L, readPage.getTotal());
            var readVo = ((List<SysMessageVo>) readPage.getRows()).getFirst();
            assertEquals(1, readVo.getReadStatus());
            assertEquals(1L, readVo.getMessageId());
            assertEquals("消息正文", readVo.getContent());
            assertEquals("/detail", readVo.getPath());
            assertEquals(Map.of("key", "value"), readVo.getData());

            query.setCategory(null);
            query.setReadStatus(null);
            var allMessages = service.queryPageList(42L, query, new PageQuery(10, 1));
            assertEquals(3L, allMessages.getTotal());
            assertEquals(List.of(3L, 2L, 1L), allMessages.getRows().stream().map(SysMessageVo::getMessageId).toList());
            var secondPage = service.queryPageList(42L, query, new PageQuery(1, 2));
            assertEquals(3L, secondPage.getTotal());
            assertEquals(List.of(2L), secondPage.getRows().stream().map(SysMessageVo::getMessageId).toList());

            query.setCategory("notice");
            assertEquals(1L, service.queryPageList(42L, query, new PageQuery(10, 1)).getTotal());
        }
    }
}
