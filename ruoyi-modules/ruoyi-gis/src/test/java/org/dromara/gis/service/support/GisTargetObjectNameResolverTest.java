package org.dromara.gis.service.support;

import org.dromara.common.core.service.DictService;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS 排口所属对象名称解析服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTargetObjectNameResolverTest {

    private final DictService dictService = mock(DictService.class);
    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);

    private GisTargetObjectNameResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new GisTargetObjectNameResolver(dictService, enterpriseMapper, riverMapper);
    }

    @Test
    void resolvesCompanyNameToIdWithTypeFilter() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(10L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "企业", DictService.SEPARATOR))
            .thenReturn("COMPANY");
        when(enterpriseMapper.selectByEnterpriseNameAndType("某某公司", "COMPANY")).thenReturn(enterprise);

        Long id = resolver.resolveId("企业", "某某公司");

        assertThat(id).isEqualTo(10L);
        verify(enterpriseMapper).selectByEnterpriseNameAndType("某某公司", "COMPANY");
    }

    @Test
    void resolvesPublicAndResidentialNameToIdWithTypeFilter() {
        GisEnterprise publicBuilding = new GisEnterprise();
        publicBuilding.setEnterpriseId(11L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "公建", DictService.SEPARATOR))
            .thenReturn("PUBLIC");
        when(enterpriseMapper.selectByEnterpriseNameAndType("某公建", "PUBLIC")).thenReturn(publicBuilding);

        assertThat(resolver.resolveId("公建", "某公建")).isEqualTo(11L);
        verify(enterpriseMapper).selectByEnterpriseNameAndType("某公建", "PUBLIC");

        GisEnterprise residential = new GisEnterprise();
        residential.setEnterpriseId(12L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "小区", DictService.SEPARATOR))
            .thenReturn("RESIDENTIAL");
        when(enterpriseMapper.selectByEnterpriseNameAndType("某小区", "RESIDENTIAL")).thenReturn(residential);

        assertThat(resolver.resolveId("小区", "某小区")).isEqualTo(12L);
        verify(enterpriseMapper).selectByEnterpriseNameAndType("某小区", "RESIDENTIAL");
    }

    @Test
    void resolvesRiverNameToId() {
        GisRiver river = new GisRiver();
        river.setRiverId(20L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "河道", DictService.SEPARATOR))
            .thenReturn("RIVER");
        when(riverMapper.selectByRiverName("某某河")).thenReturn(river);

        Long id = resolver.resolveId("河道", "某某河");

        assertThat(id).isEqualTo(20L);
    }

    @Test
    void trimsTypeLabelAndNameBeforeLookup() {
        GisRiver river = new GisRiver();
        river.setRiverId(21L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "河道", DictService.SEPARATOR))
            .thenReturn("RIVER");
        when(riverMapper.selectByRiverName("某某河")).thenReturn(river);

        Long id = resolver.resolveId("  河道  ", "  某某河  ");

        assertThat(id).isEqualTo(21L);
        verify(riverMapper).selectByRiverName("某某河");
    }

    @Test
    void returnsNullWhenNameNotFound() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "企业", DictService.SEPARATOR))
            .thenReturn("COMPANY");
        when(enterpriseMapper.selectByEnterpriseNameAndType("不存在企业", "COMPANY")).thenReturn(null);

        assertThat(resolver.resolveId("企业", "不存在企业")).isNull();
    }

    @Test
    void returnsNullWhenTypeLabelUnknown() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "未知类型", DictService.SEPARATOR))
            .thenReturn(null);

        assertThat(resolver.resolveId("未知类型", "某对象")).isNull();
        verify(enterpriseMapper, never()).selectByEnterpriseNameAndType(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsNullWhenTypeCodeNotInOutfallTargetDict() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "排水户", DictService.SEPARATOR))
            .thenReturn("ENTERPRISE");

        assertThat(resolver.resolveId("排水户", "某排水户")).isNull();
        verify(enterpriseMapper, never()).selectByEnterpriseNameAndType(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void returnsNullWhenNameOrTypeBlank() {
        assertThat(resolver.resolveId("企业", "  ")).isNull();
        assertThat(resolver.resolveId("  ", "某企业")).isNull();
        assertThat(resolver.resolveId(null, "某企业")).isNull();
        verify(enterpriseMapper, never()).selectByEnterpriseNameAndType(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
