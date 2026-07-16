package org.dromara.gis;

import org.dromara.system.api.DeptService;
import org.dromara.system.api.FormLockService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.DeptDTO;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS模块边界策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisModuleBoundaryPolicyTest {

    @Test
    void systemApiExposesOnlyContractsRequiredByGis() throws Exception {
        assertThat(FormLockService.class.getDeclaredMethod("checkOwned", String.class, String.class).getReturnType())
            .isEqualTo(Void.TYPE);

        Method upload = OssService.class.getDeclaredMethod("upload", MultipartFile.class, OssExtDTO.class);
        assertThat(upload.getReturnType()).isEqualTo(OssDTO.class);
        assertThat(OssService.class.getDeclaredMethod("download", Long.class).getReturnType())
            .isEqualTo(ResponseEntity.class);
        assertThat(OssService.class.getDeclaredMethod("deleteWithValidByIds", Collection.class, Boolean.class)
            .getReturnType()).isEqualTo(Boolean.class);

        assertThat(DeptService.class.getDeclaredMethod("selectDeptDtoById", Long.class).getReturnType())
            .isEqualTo(DeptDTO.class);
        assertThat(DeptService.class.getDeclaredMethod("selectDeptDtoByIds", Collection.class).getReturnType())
            .isEqualTo(List.class);
        assertThat(DeptDTO.class.getDeclaredField("deptCategory").getType()).isEqualTo(String.class);
        assertThat(DeptDTO.class.getDeclaredField("leader").getType()).isEqualTo(Long.class);
    }

    @Test
    void gisPomDoesNotDependOnRuoyiSystem() throws IOException {
        String pom = Files.readString(Path.of("pom.xml"));
        assertThat(pom).doesNotContain("<artifactId>ruoyi-system</artifactId>");
    }

    @Test
    void gisMainSourceDoesNotImportSystemInternalPackages() throws IOException {
        Path sourceRoot = Path.of("src/main/java");
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            List<String> violations = files
                .filter(path -> path.toString().endsWith(".java"))
                .filter(path -> {
                    try {
                        String source = Files.readString(path);
                        return source.contains("org.dromara.system.service")
                            || source.contains("org.dromara.system.domain");
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertThat(violations).isEmpty();
        }
    }
}
