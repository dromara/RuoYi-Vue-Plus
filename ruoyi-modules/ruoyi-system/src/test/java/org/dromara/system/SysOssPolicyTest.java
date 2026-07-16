package org.dromara.system;

import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.service.ISysOssService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 系统OSS API策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class SysOssPolicyTest {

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

        String source = Files.readString(Path.of("").toAbsolutePath()
            .resolve("src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java"));
        assertThat(source).contains(
            "JsonUtils.parseObject(vo.getExt1(), OssExtDTO.class)",
            "dto.setExt(ext)"
        );
        assertThat(source).doesNotContain("dto.setFileSize", "dto.setContentType");
    }
}
