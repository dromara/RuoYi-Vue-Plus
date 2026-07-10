package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS管网与节点Excel导入接口约束测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineExcelImportPolicyTest {

    @Test
    void pipelineImportEndpointUsesPipelineExcelBoAndNoImportExcelEndpoint() throws IOException {
        String source = read("src/main/java/org/dromara/gis/controller/GisPipelineController.java");

        assertThat(source).doesNotContain("/importExcel");
        assertThat(source).doesNotContain("public R<Void> importExcel");
        assertThat(source).contains("ExcelBuilder.of(new ArrayList<>(), PipelineExcelBo.class)");
        assertThat(source).contains("ExcelResult<PipelineExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineExcelBo.class)");
        assertThat(source).contains("pipelineService::importExcelRow");
    }

    @Test
    void pipelineNodeImportEndpointUsesPipelineNodeExcelBoAndNoImportExcelEndpoint() throws IOException {
        String source = read("src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java");

        assertThat(source).doesNotContain("/importExcel");
        assertThat(source).doesNotContain("public R<Void> importExcel");
        assertThat(source).contains("ExcelBuilder.of(new ArrayList<>(), PipelineNodeExcelBo.class)");
        assertThat(source).contains("ExcelResult<PipelineNodeExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineNodeExcelBo.class)");
        assertThat(source).contains("pipelineNodeService::importExcelRow");
    }

    @Test
    void pipelineServicesExposeSingleRowExcelImportOnly() throws IOException {
        String pipelineService = read("src/main/java/org/dromara/gis/service/IGisPipelineService.java");
        String pipelineNodeService = read("src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java");
        String pipelineImpl = read("src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java");
        String pipelineNodeImpl = read("src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java");

        assertThat(pipelineService).doesNotContain("MultipartFile");
        assertThat(pipelineNodeService).doesNotContain("MultipartFile");
        assertThat(pipelineService).contains("Boolean importExcelRow(PipelineExcelBo bo);");
        assertThat(pipelineNodeService).contains("Boolean importExcelRow(PipelineNodeExcelBo bo);");
        assertThat(pipelineImpl).doesNotContain("importPipelineExcelRows(List<PipelineExcelBo>");
        assertThat(pipelineNodeImpl).doesNotContain("importPipelineNodeExcelRows(List<PipelineNodeExcelBo>");
    }

    @Test
    void gisExcelImportServiceDoesNotExposeBatchImporterOverload() throws IOException {
        String importService = read("src/main/java/org/dromara/gis/service/GisExcelImportService.java");
        Path batchImporter = Path.of("").toAbsolutePath()
            .resolve("src/main/java/org/dromara/gis/service/GisExcelBatchImporter.java");

        assertThat(importService).doesNotContain("GisExcelBatchImporter");
        assertThat(Files.exists(batchImporter)).isFalse();
    }

    private String read(String relativePath) throws IOException {
        return Files.readString(Path.of("").toAbsolutePath().resolve(relativePath));
    }
}
