package org.dromara.gis;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.mapper.GisDeptDataPermissionMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期数据权限策略测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisPhase3DataPermissionPolicyTest {

    private static final List<MapperPolicy> MONITOR_DATA_MAPPERS = List.of(
        new MapperPolicy(GisMonitorDataHistoryMapper.class, GisMonitorDataHistory.class),
        new MapperPolicy(GisMonitorDataLatestMapper.class, GisMonitorDataLatest.class)
    );

    /**
     * 监测数据列表和更新入口需要按所属园区隔离。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void monitorDataMappersDeclareDeptDataPermission() throws Exception {
        for (MapperPolicy policy : MONITOR_DATA_MAPPERS) {
            assertThat(GisDeptDataPermissionMapper.class.isAssignableFrom(policy.mapperClass()))
                .as("%s 应继承GIS部门数据权限Mapper", policy.mapperClass().getSimpleName())
                .isTrue();
            assertDeptDataPermission(policy.mapperClass(), "selectVoList", Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectVoPage", IPage.class, Wrapper.class);
            assertDeptDataPermission(policy.mapperClass(), "selectById", java.io.Serializable.class);
            assertDeptDataPermission(policy.mapperClass(), "selectByIds", java.util.Collection.class);
            assertDeptDataPermission(policy.mapperClass(), "updateById", policy.entityClass());
        }
    }

    /**
     * 校验Mapper方法声明了部门数据权限。
     *
     * @param mapperClass Mapper类型
     * @param methodName 方法名
     * @param parameterTypes 参数类型
     * @throws Exception 反射失败时抛出
     */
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

    /**
     * Mapper策略。
     *
     * @param mapperClass Mapper类型
     * @param entityClass 实体类型
     */
    private record MapperPolicy(Class<?> mapperClass, Class<?> entityClass) {
    }
}
