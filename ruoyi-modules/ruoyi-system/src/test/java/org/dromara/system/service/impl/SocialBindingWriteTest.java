package org.dromara.system.service.impl;

import org.dromara.system.domain.SysSocial;
import org.dromara.system.mapper.SysSocialMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SocialBindingWriteTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void writesUseSuppliedEntityAndReportAffectedRows(int rows) {
        var mapper = mock(SysSocialMapper.class);
        var service = new SysSocialServiceImpl(mapper);
        var entity = new SysSocial();
        entity.setId(16L);
        when(mapper.insert(entity)).thenReturn(rows);
        when(mapper.updateById(entity)).thenReturn(rows);
        assertEquals(rows > 0, service.insert(entity));
        assertEquals(rows > 0, service.updateById(entity));
        verify(mapper).insert(same(entity));
        verify(mapper).updateById(same(entity));
    }
}
