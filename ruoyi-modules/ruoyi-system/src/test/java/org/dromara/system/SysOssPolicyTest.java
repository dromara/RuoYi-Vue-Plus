package org.dromara.system;

import org.dromara.common.core.utils.SpringUtils;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.dromara.system.controller.system.SysOssController;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.mapper.SysOssMapper;
import org.dromara.system.reference.OssReferenceRegistry;
import org.dromara.system.reference.SysUserOssReferenceContributor;
import org.dromara.system.service.ISysOssService;
import org.dromara.system.service.impl.SysOssServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 系统OSS API策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(SysOssPolicyTest.TestConfig.class)
class SysOssPolicyTest {

    @jakarta.annotation.Resource
    private SysOssMapper ossMapper;

    @jakarta.annotation.Resource
    private SysOssServiceImpl ossService;

    @BeforeEach
    void resetMock() {
        reset(ossMapper);
    }

    @Test
    void ossApiDtoExposesParsedExtMetadata() throws Exception {
        assertThat(OssDTO.class.getDeclaredField("ext").getType()).isEqualTo(OssExtDTO.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("ext1"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("fileSize"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThatThrownBy(() -> OssDTO.class.getDeclaredField("contentType"))
            .isInstanceOf(NoSuchFieldException.class);
        assertThat(OssExtDTO.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
        assertThat(OssExtDTO.class.getDeclaredField("contentType").getType()).isEqualTo(String.class);
        assertThat(SysOssExt.class.getSuperclass()).isEqualTo(Object.class);
        assertThat(Serializable.class.isAssignableFrom(SysOssExt.class)).isTrue();
        assertThat(SysOssExt.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
        assertThat(SysOssExt.class.getDeclaredField("contentType").getType()).isEqualTo(String.class);
    }

    @Test
    void sysOssServiceKeepsSysOssExtUploadContractAndParsesExt1ForSelectByIds() throws Exception {
        assertThat(ISysOssService.class.getDeclaredMethod("upload", MultipartFile.class, SysOssExt.class)
            .getReturnType().getSimpleName()).isEqualTo("SysOssVo");
        assertThat(ISysOssService.class.getDeclaredMethod("upload", File.class, SysOssExt.class)
            .getReturnType().getSimpleName()).isEqualTo("SysOssVo");
        assertThat(ISysOssService.class.getDeclaredMethod("updateOssExtByIds", java.util.Collection.class, SysOssExt.class)
            .getReturnType()).isEqualTo(Boolean.class);
        assertThat(org.dromara.system.api.OssService.class
            .getDeclaredMethod("updateExtByIds", java.util.Collection.class, OssExtDTO.class)
            .getReturnType()).isEqualTo(Boolean.class);

        Method updateExt = SysOssController.class.getDeclaredMethod("updateExt", Long[].class, SysOssExt.class);
        assertThat(updateExt.getAnnotation(PutMapping.class).value())
            .containsExactly("/{ossIds}/ext");
        assertThat(updateExt.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();

        String source = Files.readString(Path.of("").toAbsolutePath()
            .resolve("src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java"));
        assertThat(source).contains(
            "JsonUtils.parseObject(vo.getExt1(), OssExtDTO.class)",
            "dto.setExt(ext)",
            "mergeOssExt",
            "ossMapper.updateById"
        );
        assertThat(source).doesNotContain("dto.setFileSize", "dto.setContentType");
    }

    @Test
    void updateOssExtByIdsMergesExtMetadataWithoutDroppingUploadFields() {
        SysOss oss = new SysOss();
        oss.setOssId(1001L);
        oss.setExt1("""
            {"bizType":"gis_attachment","refType":"OPERATION_RECORD","source":"gis","isTemp":false,"fileSize":2048,"contentType":"image/jpeg"}
            """);
        when(ossMapper.selectByIds(List.of(1001L))).thenReturn(List.of(oss));
        when(ossMapper.updateById(org.mockito.ArgumentMatchers.any(SysOss.class))).thenReturn(1);
        SysOssExt update = new SysOssExt();
        update.setRefId("2001");

        Boolean result = ossService.updateOssExtByIds(List.of(1001L), update);

        assertThat(result).isTrue();
        ArgumentCaptor<SysOss> captor = ArgumentCaptor.forClass(SysOss.class);
        verify(ossMapper).updateById(captor.capture());
        String ext1 = captor.getValue().getExt1();
        assertThat(ext1).contains(
            "\"bizType\":\"gis_attachment\"",
            "\"refType\":\"OPERATION_RECORD\"",
            "\"source\":\"gis\"",
            "\"isTemp\":false",
            "\"fileSize\":2048",
            "\"contentType\":\"image/jpeg\"",
            "\"refId\":\"2001\""
        );
    }

    @Configuration
    static class TestConfig {

        @Bean
        SysOssMapper ossMapper() {
            return mock(SysOssMapper.class);
        }

        @Bean
        SysOssServiceImpl ossService(SysOssMapper ossMapper) {
            OssReferenceRegistry referenceRegistry = new OssReferenceRegistry(List.of(new SysUserOssReferenceContributor()));
            return new SysOssServiceImpl(ossMapper, referenceRegistry);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(org.dromara.common.core.constant.CacheNames.SYS_OSS);
        }
    }
}
