package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS按排水户查询排口服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisOutfallByDrainageUserServiceTest.TestConfig.class)
class GisOutfallByDrainageUserServiceTest {

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisOutfallServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
    }

    @BeforeEach
    void resetMock() {
        reset(outfallMapper, relationResponseAssembler);
    }

    @Test
    void returnsOutfallsDirectlyLinkedByTargetIdWithoutTypeFilter() {
        GisOutfallVo company = outfall(100L, "OF-001", GisOutfallTargetTypeEnum.COMPANY.getCode(), 10L);
        GisOutfallVo river = outfall(101L, "OF-002", GisOutfallTargetTypeEnum.RIVER.getCode(), 10L);
        when(outfallMapper.selectByTargetId(10L)).thenReturn(List.of(company, river));

        List<GisOutfallVo> result = service.listByDrainageUser(10L);

        assertThat(result).containsExactly(company, river);
        verify(relationResponseAssembler).enrichOutfalls(List.of(company, river));
    }

    @Test
    void returnsEmptyListWhenNoOutfallLinked() {
        when(outfallMapper.selectByTargetId(10L)).thenReturn(List.of());

        assertThat(service.listByDrainageUser(10L)).isEmpty();
        verify(relationResponseAssembler).enrichOutfalls(List.of());
    }

    @Test
    void returnsEmptyListWhenEnterpriseIdIsNull() {
        assertThat(service.listByDrainageUser(null)).isEmpty();
        verify(outfallMapper, never()).selectByTargetId(any());
    }

    @Test
    void outfallMapperBuildsTargetIdConditionWithoutTypeFilter() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        mapper.selectByTargetId(10L);

        var captor = forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertThat(sql).contains("target_id =");
        assertThat(sql).doesNotContain("target_type");
        assertThat(sql).contains("outfall_code ASC");
        assertThat(sql).contains("outfall_id ASC");
    }

    @Test
    void outfallMapperSkipsNullTargetIdWithoutQuery() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        assertThat(mapper.selectByTargetId(null)).isEmpty();

        verify(mapper, never()).selectVoList(any(Wrapper.class));
    }

    private GisOutfallVo outfall(Long outfallId, String outfallCode, String targetType, Long targetId) {
        GisOutfallVo vo = new GisOutfallVo();
        vo.setOutfallId(outfallId);
        vo.setOutfallCode(outfallCode);
        vo.setOutfallName("排口" + outfallCode);
        vo.setTargetType(targetType);
        vo.setTargetId(targetId);
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisOutfallServiceImpl gisOutfallService(GisOutfallMapper outfallMapper,
                                                GisRelationResponseAssembler relationResponseAssembler,
                                                BusinessCodeService businessCodeService) {
            return new GisOutfallServiceImpl(outfallMapper, null, null, null, relationResponseAssembler,
                businessCodeService);
        }
    }
}
