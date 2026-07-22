package org.dromara.gis;

import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS监测设备绑定策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDeviceBindPolicyTest {

    /**
     * 校验监测设备不再保留旧安装位置字段。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void monitorDeviceRemovesLegacyInstallLocationField() throws Exception {
        assertNoField(GisMonitorDevice.class, "installLocation");
        assertNoField(GisMonitorDeviceBo.class, "installLocation");
        assertNoField(GisMonitorDeviceVo.class, "installLocation");

        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        assertThat(sql).doesNotContain("install_location");
    }

    /**
     * 校验监测设备支持位置描述字段。
     *
     * @throws Exception 反射或读取SQL失败时抛出
     */
    @Test
    void monitorDeviceDeclaresAddressFieldAsLocationDescription() throws Exception {
        assertThat(GisMonitorDevice.class.getDeclaredField("address").getType()).isEqualTo(String.class);
        assertThat(GisMonitorDeviceBo.class.getDeclaredField("address").getType()).isEqualTo(String.class);
        assertThat(GisMonitorDeviceVo.class.getDeclaredField("address").getType()).isEqualTo(String.class);

        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        assertThat(sql).contains("address           varchar(255) null comment '位置描述'");
    }

    /**
     * 校验监测设备写操作记录业务变更日志。
     *
     * @throws Exception 读取源码失败时抛出
     */
    @Test
    void monitorDeviceWriteEndpointsRecordChangeLog() throws Exception {
        String source = Files.readString(repositoryRoot().resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java"));

        assertThat(source).contains("private final GisAuditLogService auditLogService;");
        assertThat(source).contains("auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), GisChangeOperationTypeEnum.INSERT");
        assertThat(source).contains("auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), GisChangeOperationTypeEnum.UPDATE");
        assertThat(source).contains("auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, bo.getDeviceId(), operationType");
        assertThat(source).contains("auditLogService.recordChange(GisChangeBizTypeEnum.MONITOR_DEVICE, before.getDeviceId(), GisChangeOperationTypeEnum.DELETE");
    }

    /**
     * 断言类中不存在指定字段。
     *
     * @param clazz 类
     * @param fieldName 字段名
     */
    private void assertNoField(Class<?> clazz, String fieldName) {
        assertThatThrownBy(() -> clazz.getDeclaredField(fieldName))
            .isInstanceOf(NoSuchFieldException.class);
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
