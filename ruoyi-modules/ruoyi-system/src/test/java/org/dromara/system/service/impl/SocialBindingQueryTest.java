package org.dromara.system.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.mybatis.core.mapper.LambdaCrudChainWrapper;
import org.dromara.system.domain.SysSocial;
import org.dromara.system.mapper.SysSocialMapper;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SocialBindingQueryTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void deletesOnlyBindingOwnedBySpecifiedUser(int affectedRows) {
        var mapper = mock(SysSocialMapper.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "social-delete"), SysSocial.class);
        when(mapper.currentModelClass()).thenReturn(SysSocial.class);
        var query = new LambdaCrudChainWrapper<SysSocial, SysSocial>(mapper);
        when(mapper.lambda()).thenReturn(query);
        when(mapper.delete(query)).thenReturn(affectedRows);

        assertEquals(affectedRows > 0, new SysSocialServiceImpl(mapper).deleteById(71L, 42L));
        assertTrue(query.getSqlSegment().contains("id ="));
        assertTrue(query.getSqlSegment().contains("user_id ="));
        assertEquals(Set.of(71L, 42L), Set.copyOf(query.getParamNameValuePairs().values()));
        verify(mapper).delete(query);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true,false})
    void usesRequestedBindingCriteria(boolean byExternalIdOnly) {
        var mapper = mock(SysSocialMapper.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "social"), SysSocial.class);
        when(mapper.currentModelClass()).thenReturn(SysSocial.class);
        var query = new LambdaCrudChainWrapper<SysSocial, SysSocial>(mapper);
        when(mapper.lambda()).thenReturn(query);
        var result = List.of(new SysSocial());
        when(mapper.selectList(query)).thenReturn(result);
        var service = new SysSocialServiceImpl(mapper);
        assertEquals(result, byExternalIdOnly ? service.listByAuthId("external") : service.listByUserIdAndSource(9L, "github"));
        String sql = query.getSqlSegment();
        assertEquals(byExternalIdOnly, sql.contains("auth_id ="));
        assertEquals(!byExternalIdOnly, sql.contains("source ="));
        assertEquals(!byExternalIdOnly, sql.contains("user_id ="));
        assertEquals(byExternalIdOnly ? Set.of("external") : Set.of("github",9L),
            Set.copyOf(query.getParamNameValuePairs().values()));
    }
}
