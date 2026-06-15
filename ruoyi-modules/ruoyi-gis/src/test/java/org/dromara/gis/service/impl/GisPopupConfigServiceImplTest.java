package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisPopupConfig;
import org.dromara.gis.domain.bo.GisPopupConfigBo;
import org.dromara.gis.domain.bo.GisPopupConfigBoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisPopupConfigVo;
import org.dromara.gis.domain.vo.GisPopupConfigVoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyEdgeVoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.mapper.GisPopupConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS弹窗配置服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPopupConfigServiceImplTest.TestConfig.class)
class GisPopupConfigServiceImplTest {

    @Autowired
    private GisPopupConfigMapper popupConfigMapper;

    @Autowired
    private GisPopupConfigServiceImpl service;

    @BeforeEach
    void resetMock() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "gisPopupConfigMapper"), GisPopupConfig.class);
        reset(popupConfigMapper);
    }

    @Test
    void queryConfigTreeMergesCommonAndFeatureConfigThenSortsChildren() {
        GisPopupConfigVo commonRoot = config(1L, 0L, null, "common", "通用", 1);
        GisPopupConfigVo enterpriseRoot = config(2L, 0L, "enterprise", "enterprise", "企业", 2);
        GisPopupConfigVo childA = config(4L, 2L, "enterprise", "archives", "附件资料", 20);
        GisPopupConfigVo childB = config(3L, 2L, "enterprise", "basic", "基础信息", 10);
        when(popupConfigMapper.selectVoList(any(LambdaQueryWrapper.class)))
            .thenReturn(List.of(childA, enterpriseRoot, commonRoot, childB));

        List<GisPopupConfigVo> tree = service.queryConfigTree("enterprise");

        assertThat(tree)
            .extracting(GisPopupConfigVo::getConfigCode)
            .containsExactly("common", "enterprise");
        assertThat(tree.get(1).getChildren())
            .extracting(GisPopupConfigVo::getConfigCode)
            .containsExactly("basic", "archives");
    }

    @Test
    void updateRejectsSelfParent() {
        GisPopupConfigBo bo = new GisPopupConfigBo();
        bo.setConfigId(10L);
        bo.setParentId(10L);
        bo.setConfigCode("basic");
        bo.setConfigName("基础信息");

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("父级配置不能选择自身");
    }

    @Test
    void deleteRejectsConfigWithChildren() {
        when(popupConfigMapper.countByParentId(10L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(10L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("存在子级配置，不能删除");
    }

    private GisPopupConfigVo config(Long configId, Long parentId, String featureType, String configCode,
                                    String configName, Integer sortOrder) {
        GisPopupConfigVo config = new GisPopupConfigVo();
        config.setConfigId(configId);
        config.setParentId(parentId);
        config.setFeatureType(featureType);
        config.setConfigCode(configCode);
        config.setConfigName(configName);
        config.setSortOrder(sortOrder);
        return config;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPopupConfigMapper popupConfigMapper() {
            return mock(GisPopupConfigMapper.class);
        }

        @Bean
        GisPopupConfigServiceImpl gisPopupConfigService(GisPopupConfigMapper popupConfigMapper) {
            return new GisPopupConfigServiceImpl(popupConfigMapper);
        }

        @Bean
        GisPopupConfigBoToGisPopupConfigMapperImpl gisPopupConfigBoToGisPopupConfigMapper() {
            return new GisPopupConfigBoToGisPopupConfigMapperImpl();
        }

        @Bean
        GisPopupConfigVoToGisPopupConfigMapperImpl gisPopupConfigVoToGisPopupConfigMapper() {
            return new GisPopupConfigVoToGisPopupConfigMapperImpl();
        }

        @Bean
        GisTopologyEdgeBoToGisTopologyEdgeMapperImpl gisTopologyEdgeBoToGisTopologyEdgeMapper() {
            return new GisTopologyEdgeBoToGisTopologyEdgeMapperImpl();
        }

        @Bean
        GisTopologyEdgeVoToGisTopologyEdgeMapperImpl gisTopologyEdgeVoToGisTopologyEdgeMapper() {
            return new GisTopologyEdgeVoToGisTopologyEdgeMapperImpl();
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(
                new io.github.linpeilie.mapstruct.SpringConverterFactory(applicationContext)
            );
        }
    }
}
