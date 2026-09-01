package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.R;
import org.dromara.gis.controller.GisStatisticsController;
import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisFacilityStatisticsVo;
import org.dromara.gis.domain.vo.GisOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineLengthStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverStatisticsVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS统计控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisStatisticsControllerPolicyTest {

    /**
     * 统计接口暴露预期只读路由、权限和返回类型。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void statisticsEndpointsExposeReadOnlyQueryContract() throws Exception {
        assertThat(GisStatisticsController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/statistics");

        assertEndpoint("enterprise", "/enterprise", GisEnterpriseStatisticsVo.class, 0);
        assertEndpoint("pipelineLength", "/pipeline-length", GisPipelineLengthStatisticsVo.class, 1);
        assertEndpoint("outfall", "/outfall", GisOutfallStatisticsVo.class, 0);
        assertEndpoint("river", "/river", GisRiverStatisticsVo.class, 0);
        assertEndpoint("facility", "/facility", GisFacilityStatisticsVo.class, 0);
    }

    /**
     * 全量与增量SQL均初始化 gis:statistics:query 按钮权限，保证角色管理可分配统计接口权限。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void statisticsQueryButtonPermissionIsInitialized() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        assertThat(sql).contains("GIS数据统计查询");
        assertThat(sql).contains("gis:statistics:query");

        Path updateSql = repositoryRoot().resolve("script/sql/update/2026-09-01-gis-statistics-permission.sql");
        assertThat(updateSql).as("数据统计按钮权限增量SQL必须存在").isRegularFile();
        String update = Files.readString(updateSql);
        assertThat(update).contains("GIS数据统计查询");
        assertThat(update).contains("gis:statistics:query");
        assertThat(update).contains("insert ignore");
    }

    /**
     * 定位仓库根目录。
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

    /**
     * 断言单个统计接口的契约。
     *
     * @param methodName 方法名
     * @param path 路由
     * @param voType 返回视图类型
     * @param paramCount 参数个数
     * @throws Exception 反射失败时抛出
     */
    private static void assertEndpoint(String methodName, String path, Class<?> voType, int paramCount) throws Exception {
        Method method = GisStatisticsController.class.getDeclaredMethod(methodName,
            paramCount == 0 ? new Class<?>[0] : new Class<?>[] { String.class });

        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly(path);
        assertThat(method.getAnnotation(PostMapping.class)).isNull();
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:statistics:query");

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        assertThat(parameterizedReturnType.getActualTypeArguments())
            .containsExactly(voType);

        assertThat(method.getParameters()).hasSize(paramCount);
        for (int i = 0; i < paramCount; i++) {
            assertThat(method.getParameters()[i].getAnnotation(RequestParam.class)).isNotNull();
            assertThat(method.getParameters()[i].getType()).isEqualTo(String.class);
        }
    }
}
