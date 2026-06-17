package org.dromara.gis;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisDeviceBindMapper;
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
        new MapperPolicy(GisMonitorDeviceMapper.class, GisMonitorDevice.class),
        new MapperPolicy(GisDeviceBindMapper.class, GisDeviceBind.class)
    );

    @Test
    public void coreMappersDeclareDataPermissionOnListPageUpdateAndDeleteEntrypoints() throws Exception {
        for (MapperPolicy policy : CORE_MAPPERS) {
            assertDeptDataPermission(policy.mapperClass(), "selectVoList", Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectVoPage", IPage.class, Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectById", java.io.Serializable.class);
            assertDeptDataPermission(policy.mapperClass(), "updateById", policy.entityClass());
            assertDeptDataPermission(policy.mapperClass(), "deleteByIds", java.util.Collection.class);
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

    private record MapperPolicy(Class<?> mapperClass, Class<?> entityClass) {
    }
}
