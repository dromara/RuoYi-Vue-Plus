package org.dromara.system.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.system.domain.SysMessage;
import org.dromara.system.domain.SysMessageRead;
import org.dromara.system.mapper.SysMessageMapper;
import org.dromara.system.mapper.SysMessageReadMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MessageBoxQueryTest {
    @Test
    void returnsUnreadCountsForEachCategory() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "messages");
        TableInfoHelper.initTableInfo(assistant, SysMessage.class);
        TableInfoHelper.initTableInfo(assistant, SysMessageRead.class);
        var reads = mock(SysMessageReadMapper.class);
        when(reads.selectJoinPage(any(Page.class), eq(SysMessage.class), any())).thenAnswer(call -> {
            Page<SysMessage> page = call.getArgument(0);
            assertEquals(10, page.getSize());
            page.setTotal(12);
            return page;
        });
        var service = new SysMessageServiceImpl(mock(SysMessageMapper.class), reads, mock(SysUserMapper.class));
        var box = service.queryMessageBox(42L);
        assertEquals(12L, box.getSystemCount());
        assertEquals(12L, box.getNoticeCount());
        assertEquals(12L, box.getWorkflowCount());
        verify(reads, times(3)).selectJoinPage(any(Page.class), eq(SysMessage.class), any());
    }
}
