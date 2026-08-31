package org.dromara.gis;

import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS数据库结构契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDatabaseSchemaContractTest {

    @Test
    void pipelineModelsRetainRegionNameColumn() {
        assertThat(GisPipeline.class).hasDeclaredFields("regionName");
        assertThat(GisPipelineNode.class).hasDeclaredFields("regionName");
        assertThat(GisPipelineBo.class).hasDeclaredFields("regionName");
    }

    @Test
    void pipelineImportAndCoordinateUpdatePersistRegionName() throws IOException {
        String pipelineService = read("src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java");
        String layerService = read("src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java");

        assertThat(pipelineService).contains("pipeline.setRegionName(bo.getRegionName())");
        assertThat(layerService).contains(".set(GisPipelineNode::getRegionName,regionName)");
    }

    @Test
    void layerOpacityUsesExactDecimalType() throws NoSuchFieldException {
        assertThat(GisLayer.class.getDeclaredField("opacity").getType()).isEqualTo(BigDecimal.class);
        assertThat(GisLayerBo.class.getDeclaredField("opacity").getType()).isEqualTo(BigDecimal.class);
        assertThat(GisLayerVo.class.getDeclaredField("opacity").getType()).isEqualTo(BigDecimal.class);
    }

    @Test
    void gisSqlRetainsVerifiedDatabaseColumns() throws IOException {
        Path repositoryRoot = Path.of("").toAbsolutePath().getParent().getParent();
        String sql = Files.readString(repositoryRoot.resolve("script/sql/gis.sql")).toLowerCase();

        assertThat(sql).contains("region_name       varchar(128)");
        assertThat(sql).contains("region_name      varchar(128)");
        assertThat(sql).contains("`opacity` decimal(5, 2)");
    }

    private String read(String relativePath) throws IOException {
        return Files.readString(Path.of("").toAbsolutePath().resolve(relativePath));
    }
}
