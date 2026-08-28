package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排口统计口径契约测试。
 * 污水排口与雨水排口必须按企业类排口（企业、公建、小区）统计，两者之和等于企业排口总数。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisStatisticsOutfallPolicyTest {

    /**
     * 排口统计 Mapper 必须提供企业类排口按类型统计方法，且不允许再按全量排口统计污水/雨水。
     *
     * @throws Exception 读取文件失败时抛出
     */
    @Test
    void outfallStatisticsCountsOnlyEnterpriseTargets() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        String mapper = Files.readString(root.resolve("src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java"));
        String service = Files.readString(root.resolve("src/main/java/org/dromara/gis/service/impl/GisStatisticsServiceImpl.java"));

        // Mapper 提供企业类排口按排口类型统计方法，且 SQL 限定企业类所属对象类型
        assertThat(mapper)
            .contains("countEnterpriseOutfallByType")
            .contains("target_type in")
            .contains("foreach collection=\"targetTypes\"");
        // 旧的按全量排口统计方法已移除，避免污水/雨水口径回退
        assertThat(mapper).doesNotContain("countByOutfallType");

        // Service 污水/雨水排口必须按企业类排口统计，并传入企业类编码集合
        assertThat(service)
            .contains("countEnterpriseOutfallByType(")
            .contains("GisOutfallTypeEnum.SEWAGE.getCode(), enterpriseTargetTypes)")
            .contains("GisOutfallTypeEnum.RAIN.getCode(), enterpriseTargetTypes)")
            .contains("GisOutfallTargetTypeEnum.enterpriseCodes()")
            .contains("两者之和等于企业排口总数");
        assertThat(service).doesNotContain("countByOutfallType");
    }
}
