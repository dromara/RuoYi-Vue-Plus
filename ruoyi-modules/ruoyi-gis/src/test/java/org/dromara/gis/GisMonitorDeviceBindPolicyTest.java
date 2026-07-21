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
