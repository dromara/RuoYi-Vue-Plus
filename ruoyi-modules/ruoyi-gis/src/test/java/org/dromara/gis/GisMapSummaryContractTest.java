package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图摘要英文键契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapSummaryContractTest {

    private static final List<String> FORBIDDEN_CHINESE_KEYS = List.of(
        "企业名称", "所属园区", "所属行业", "企业编号",
        "排口名称", "所属企业", "接入河道", "排口编号",
        "应急池名称", "总容量", "应急池编号",
        "河道名称", "河道长度", "河道编号",
        "设施名称", "所属河道", "设施类型", "设施编号",
        "管网名称", "管网类型", "总长度", "管网编号",
        "节点名称", "节点类型", "节点编号",
        "设备名称", "设备类型", "健康状态", "设备编号",
        "标注名称", "标注类型", "处理状态", "可见范围"
    );

    @Test
    void mapSummaryProducersUseEnglishCamelCaseKeysOnly() throws Exception {
        Path root = repositoryRoot();
        String assembler = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java"
        ));

        FORBIDDEN_CHINESE_KEYS.forEach(key -> {
            assertThat(assembler).doesNotContain("\"" + key + "\"");
        });
        assertThat(assembler).contains(
            "\"enterpriseName\"", "\"outfallName\"", "\"poolName\"",
            "\"riverName\"", "\"facilityName\"", "\"pipelineName\"",
            "\"pipelineNodeName\"", "\"nodeType\"", "\"deviceName\"",
            "\"markerName\""
        );
    }

    @Test
    void mapSearchItemsDoNotExposeSummary() throws Exception {
        Path root = repositoryRoot();
        String searchItemVo = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchItemVo.java"
        ));
        String favoriteVo = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFavoriteVo.java"
        ));
        String service = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java"
        ));

        assertThat(searchItemVo)
            .doesNotContain("Map<String, Object>")
            .doesNotContain("summary")
            .doesNotContain("private String enterpriseName")
            .doesNotContain("private Long outfallCount")
            .doesNotContain("private String pipelineNodeName")
            .doesNotContain("private Integer inletCount")
            .contains("private Object detail");
        assertThat(favoriteVo)
            .doesNotContain("Map<String, Object>")
            .doesNotContain("summary")
            .contains("extends GisMapSearchItemVo");
        assertThat(service).contains(
            "item.setDetail("
        ).doesNotContain(
            "searchSummary(",
            "setSummary(",
            "item.setEnterpriseName(",
            "item.setOutfallCount(",
            "item.setPipelineNodeName(",
            "item.setInletCount("
        );
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
