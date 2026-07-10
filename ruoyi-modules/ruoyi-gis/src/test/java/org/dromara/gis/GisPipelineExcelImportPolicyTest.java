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
        assertThat(source).contains("excelImportService.importBatchData");
        assertThat(source).contains("pipelineService::importExcelRows");
    }

    @Test
    void pipelineNodeImportEndpointUsesPipelineNodeExcelBoAndNoImportExcelEndpoint() throws IOException {
        String source = read("src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java");

        assertThat(source).doesNotContain("/importExcel");
        assertThat(source).doesNotContain("public R<Void> importExcel");
        assertThat(source).contains("ExcelBuilder.of(new ArrayList<>(), PipelineNodeExcelBo.class)");
        assertThat(source).contains("ExcelResult<PipelineNodeExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineNodeExcelBo.class)");
        assertThat(source).contains("excelImportService.importBatchData");
        assertThat(source).contains("pipelineNodeService::importExcelRows");
    }

    @Test
    void pipelineServicesExposeBatchExcelImport() throws IOException {
        String pipelineService = read("src/main/java/org/dromara/gis/service/IGisPipelineService.java");
        String pipelineNodeService = read("src/main/java/org/dromara/gis/service/IGisPipelineNodeService.java");

        assertThat(pipelineService).doesNotContain("MultipartFile");
        assertThat(pipelineNodeService).doesNotContain("MultipartFile");
        assertThat(pipelineService).contains("Boolean importExcelRow(PipelineExcelBo bo);");
        assertThat(pipelineNodeService).contains("Boolean importExcelRow(PipelineNodeExcelBo bo);");
        assertThat(pipelineService).contains("Boolean importExcelRows(List<PipelineExcelBo> rows);");
        assertThat(pipelineNodeService).contains("Boolean importExcelRows(List<PipelineNodeExcelBo> rows);");
    }

    @Test
    void gisExcelImportServiceExposesBatchImportMethodWithoutCustomImporterType() throws IOException {
        String importService = read("src/main/java/org/dromara/gis/service/GisExcelImportService.java");
        Path batchImporter = Path.of("").toAbsolutePath()
            .resolve("src/main/java/org/dromara/gis/service/GisExcelBatchImporter.java");

        assertThat(importService).contains("String importBatchData(");
        assertThat(importService).doesNotContain("GisExcelBatchImporter");
        assertThat(Files.exists(batchImporter)).isFalse();
    }

    @Test
    void pipelineExcelImportDoesNotUseCustomUpsertSql() throws IOException {
        String pipelineMapper = read("src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java");
        String pipelineNodeMapper = read("src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java");
        String pipelineXml = readIfExists("src/main/resources/mapper/pipeline/GisPipelineMapper.xml");
        String pipelineNodeXml = readIfExists("src/main/resources/mapper/pipelinenode/GisPipelineNodeMapper.xml");

        assertThat(pipelineMapper).doesNotContain("insertOrUpdateBatchByCode");
        assertThat(pipelineNodeMapper).doesNotContain("insertOrUpdateBatchByCode");
        assertThat(pipelineXml).doesNotContain("insertOrUpdateBatchByCode", "ON DUPLICATE KEY UPDATE");
        assertThat(pipelineNodeXml).doesNotContain("insertOrUpdateBatchByCode", "ON DUPLICATE KEY UPDATE");
    }

    private String read(String relativePath) throws IOException {
        return Files.readString(Path.of("").toAbsolutePath().resolve(relativePath));
    }

    private String readIfExists(String relativePath) throws IOException {
        Path path = Path.of("").toAbsolutePath().resolve(relativePath);
        return Files.exists(path) ? Files.readString(path) : "";
    }
}
