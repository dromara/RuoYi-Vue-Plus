package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 设施统计口径契约测试。
 * 雨水井（RAIN_WELL）与雨水篦（RAIN_GRATE）为独立节点类型按类型统计，
 * 泵站/节制闸按水利设施类型统计，监测设备按设备表统计。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisStatisticsFacilityPolicyTest {

    /**
     * 设施统计 Mapper 与 Service 必须按预期口径统计。
     *
     * @throws Exception 读取文件失败时抛出
     */
    @Test
    void facilityStatisticsFollowsExpectedCountingRules() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        String nodeMapper = Files.readString(root.resolve("src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java"));
        String facilityMapper = Files.readString(root.resolve("src/main/java/org/dromara/gis/mapper/GisHydraulicFacilityMapper.java"));
        String deviceMapper = Files.readString(root.resolve("src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java"));
        String service = Files.readString(root.resolve("src/main/java/org/dromara/gis/service/impl/GisStatisticsServiceImpl.java"));

        // 雨水井：独立节点类型 RAIN_WELL
        assertThat(nodeMapper)
            .contains("countRainWell")
            .contains("node_type = 'RAIN_WELL'");
        // 雨水篦：独立节点类型 RAIN_GRATE
        assertThat(nodeMapper)
            .contains("countRainGrate")
            .contains("node_type = 'RAIN_GRATE'");
        // 污水井：节点类型 SEWAGE_WELL
        assertThat(nodeMapper)
            .contains("countSewageWell")
            .contains("node_type = 'SEWAGE_WELL'");

        // 泵站/节制闸：按水利设施类型统计
        assertThat(facilityMapper)
            .contains("countByFacilityType")
            .contains("facility_type = #{facilityType}");

        // 监测设备：按设备表统计未删除数据
        assertThat(deviceMapper)
            .contains("countAll")
            .contains("from gis_monitor_device")
            .contains("del_flag = '0'");

        // Service 组装口径：雨水井/雨水篦/污水井/泵站/节制闸/监测设备
        assertThat(service)
            .contains("countRainWell()")
            .contains("countRainGrate()")
            .contains("countSewageWell()")
            .contains("GisHydraulicFacilityTypeEnum.PUMP_STATION.getCode()")
            .contains("GisHydraulicFacilityTypeEnum.GATE.getCode()")
            .contains("monitorDeviceMapper.countAll()")
            .contains("setRainWellTotal")
            .contains("setRainGrateTotal")
            .contains("setSewageWellTotal")
            .contains("setPumpStationTotal")
            .contains("setCheckGateTotal")
            .contains("setMonitorDeviceTotal");
    }
}
