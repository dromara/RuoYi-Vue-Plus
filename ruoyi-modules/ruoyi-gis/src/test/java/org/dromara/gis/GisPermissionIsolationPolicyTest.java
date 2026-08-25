package org.dromara.gis;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.controller.GisDeviceBindController;
import org.dromara.gis.controller.GisEmergencyPoolController;
import org.dromara.gis.controller.GisEnterpriseController;
import org.dromara.gis.controller.GisHydraulicFacilityController;
import org.dromara.gis.controller.GisMonitorDeviceController;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.controller.GisPipelineController;
import org.dromara.gis.controller.GisPipelineNodeController;
import org.dromara.gis.controller.GisRiverController;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisDeptDataPermissionMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS数据权限隔离策略测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
public class GisPermissionIsolationPolicyTest {

    private static final List<MapperPolicy> CORE_MAPPERS = List.of(
        new MapperPolicy(GisEnterpriseMapper.class, GisEnterprise.class),
        new MapperPolicy(GisOutfallMapper.class, GisOutfall.class),
        new MapperPolicy(GisEmergencyPoolMapper.class, GisEmergencyPool.class),
        new MapperPolicy(GisRiverMapper.class, GisRiver.class),
        new MapperPolicy(GisHydraulicFacilityMapper.class, GisHydraulicFacility.class),
        new MapperPolicy(GisPipelineMapper.class, GisPipeline.class),
        new MapperPolicy(GisPipelineNodeMapper.class, GisPipelineNode.class),
        new MapperPolicy(GisMonitorDeviceMapper.class, GisMonitorDevice.class)
    );

    private static final List<ControllerPolicy> CORE_CONTROLLERS = List.of(
        new ControllerPolicy(GisEnterpriseController.class, "enterpriseService", "importByBo"),
        new ControllerPolicy(GisOutfallController.class, "outfallService", "importByBo"),
        new ControllerPolicy(GisEmergencyPoolController.class, "emergencyPoolService", "insertByBo"),
        new ControllerPolicy(GisRiverController.class, "riverService", "insertByBo"),
        new ControllerPolicy(GisHydraulicFacilityController.class, "hydraulicFacilityService", "insertByBo"),
        new ControllerPolicy(GisPipelineController.class, "pipelineService", "importExcelRows"),
        new ControllerPolicy(GisPipelineNodeController.class, "pipelineNodeService", "importExcelRows"),
        new ControllerPolicy(GisMonitorDeviceController.class, "monitorDeviceService", "insertByBo"),
        new ControllerPolicy(GisDeviceBindController.class, "deviceBindService", "insertByBo")
    );

    @Test
    public void coreMappersDeclareDataPermissionOnListPageUpdateAndDeleteEntrypoints() throws Exception {
        for (MapperPolicy policy : CORE_MAPPERS) {
            assertDeptDataPermission(policy.mapperClass(), "selectVoList", Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectVoPage", IPage.class, Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectById", java.io.Serializable.class);
            assertDeptDataPermission(policy.mapperClass(), "selectByIds", java.util.Collection.class);
            assertDeptDataPermission(policy.mapperClass(), "updateById", policy.entityClass());
            assertThat(policy.mapperClass().getMethod("deleteByIds", java.util.Collection.class).getDeclaringClass())
                .as("%s#deleteByIds(Collection) 应保留 MyBatis-Plus 默认方法以传递 mpFillEt", policy.mapperClass().getSimpleName())
                .isEqualTo(BaseMapper.class);
            assertThat(policy.mapperClass().getMethod("deleteByIds", java.util.Collection.class, boolean.class).getDeclaringClass())
                .as("%s#deleteByIds(Collection, boolean) 应保留 MyBatis-Plus 默认方法以传递 mpFillEt", policy.mapperClass().getSimpleName())
                .isEqualTo(BaseMapper.class);
        }
    }

    @Test
    public void deviceBindMapperDoesNotApplyDepartmentDataPermission() throws Exception {
        assertThat(GisDeptDataPermissionMapper.class.isAssignableFrom(GisDeviceBindMapper.class))
            .as("设备绑定查询不应访问绑定表不存在的 dept_id 字段")
            .isFalse();
        assertNoDataPermission(GisDeviceBindMapper.class, "selectVoList", Wrapper.class);
        assertNoDataPermission(GisDeviceBindMapper.class, "selectVoPage", IPage.class, Wrapper.class);
        assertNoDataPermission(GisDeviceBindMapper.class, "selectById", java.io.Serializable.class);
        assertNoDataPermission(GisDeviceBindMapper.class, "updateById", Object.class);
    }

    @Test
    public void coreControllersExportAndImportReusePermissionAwareServiceEntrypoints() throws Exception {
        for (ControllerPolicy policy : CORE_CONTROLLERS) {
            String source = Files.readString(sourcePath(policy.controllerClass()));
            String serviceField = policy.serviceField();
            assertThat(source)
                .as("%s 导出应复用受数据权限限制的 queryList", policy.controllerClass().getSimpleName())
                .contains(serviceField + ".queryList(bo)");
            assertThat(source)
                .as("%s 导入应复用服务校验链路", policy.controllerClass().getSimpleName())
                .contains(serviceField + "::" + policy.importMethod());
        }
    }

    private static void assertDeptDataPermission(Class<?> mapperClass, String methodName, Class<?>... parameterTypes) throws Exception {
        Method method = mapperClass.getMethod(methodName, parameterTypes);
        DataPermission permission = method.getAnnotation(DataPermission.class);
        assertThat(permission)
            .as("%s#%s 应声明数据权限", mapperClass.getSimpleName(), methodName)
            .isNotNull();
        assertThat(permission.value())
            .as("%s#%s 应按 dept_id 隔离", mapperClass.getSimpleName(), methodName)
            .anySatisfy(column -> {
                assertThat(column.key()).contains("deptName");
                assertThat(column.value()).contains("dept_id");
            });
    }

    private static void assertNoDataPermission(Class<?> mapperClass, String methodName, Class<?>... parameterTypes) throws Exception {
        Method method = mapperClass.getMethod(methodName, parameterTypes);
        assertThat(method.getAnnotation(DataPermission.class))
            .as("%s#%s 不应声明数据权限", mapperClass.getSimpleName(), methodName)
            .isNull();
    }

    private static Path sourcePath(Class<?> controllerClass) {
        Path workingDirectory = Path.of("").toAbsolutePath();
        Path sourceRoot = workingDirectory.endsWith("ruoyi-gis")
            ? workingDirectory.resolve("src/main/java")
            : workingDirectory.resolve("ruoyi-modules/ruoyi-gis/src/main/java");
        return sourceRoot.resolve(controllerClass.getName().replace('.', '/') + ".java");
    }

    private record MapperPolicy(Class<?> mapperClass, Class<?> entityClass) {
    }

    private record ControllerPolicy(Class<?> controllerClass, String serviceField, String importMethod) {
    }
}
