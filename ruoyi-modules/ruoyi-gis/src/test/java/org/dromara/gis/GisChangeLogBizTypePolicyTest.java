package org.dromara.gis;

import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS变更日志业务类型策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisChangeLogBizTypePolicyTest {

    /**
     * 校验变更日志业务类型使用统一枚举编码。
     *
     * @throws Exception 读取源码失败时抛出
     */
    @Test
    void changeLogRecordersUseUnifiedBizTypeEnumCodes() throws Exception {
        assertThat(GisChangeBizTypeEnum.MONITOR_DEVICE.getCode()).isEqualTo("MONITOR_DEVICE");
        assertThat(GisChangeBizTypeEnum.HYDRAULIC_FACILITY.getCode()).isEqualTo("HYDRAULIC_FACILITY");
        assertThat(GisChangeBizTypeEnum.DEVICE_BIND.getCode()).isEqualTo("DEVICE_BIND");

        String auditServiceSource = Files.readString(repositoryRoot().resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAuditLogService.java"));
        assertThat(auditServiceSource).contains("GisChangeBizTypeEnum bizType");
        assertThat(auditServiceSource).doesNotContain("String bizType,");

        for (Path controller : Files.list(repositoryRoot().resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller")).toList()) {
            String source = Files.readString(controller);
            if (!source.contains("recordChange(")) {
                continue;
            }
            assertThat(source)
                .as(controller.getFileName().toString())
                .doesNotContain("recordChange(\"")
                .contains("GisChangeBizTypeEnum.");
        }
    }

    /**
     * 查找仓库根目录。
     *
     * @return 仓库根目录
     */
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
