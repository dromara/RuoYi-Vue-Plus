package org.dromara.gis;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.bo.GisWarningPopupBo;
import org.dromara.gis.service.impl.GisWarningPopupServiceImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 报警提示窗列表默认排序契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningPopupQueryOrderPolicyTest {

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
            new MapperBuilderAssistant(new MybatisConfiguration(), ""), GisWarningPopup.class);
    }

    /**
     * 活动提示窗优先，其后按当前报警等级从高到低，并以最近更新和主键稳定排序。
     */
    @Test
    void defaultPageOrderPutsActivePopupsFirstThenLevelDesc() throws Exception {
        String sql = buildQueryWrapperSql(new GisWarningPopupBo())
            .toUpperCase(Locale.ROOT)
            .replaceAll("\\s+", " ");

        assertThat(sql).contains(
            "ORDER BY CASE WHEN POPUP_STATUS = 'ACTIVE' THEN 0 ELSE 1 END ASC, "
                + "CASE WHEN WARNING_LEVEL = 'LEVEL_3' THEN 3 "
                + "WHEN WARNING_LEVEL = 'LEVEL_2' THEN 2 "
                + "WHEN WARNING_LEVEL = 'LEVEL_1' THEN 1 ELSE 0 END DESC, "
                + "LATEST_UPDATE_TIME DESC, POPUP_ID DESC");
    }

    /**
     * 反射调用私有的查询条件构建器并取出 SQL 片段。
     *
     * @param bo 查询条件
     * @return SQL 片段
     * @throws Exception 反射失败
     */
    private static String buildQueryWrapperSql(GisWarningPopupBo bo) throws Exception {
        GisWarningPopupServiceImpl service =
            new GisWarningPopupServiceImpl(null, null, null, null, null);
        Method method = GisWarningPopupServiceImpl.class
            .getDeclaredMethod("buildQueryWrapper", GisWarningPopupBo.class);
        method.setAccessible(true);
        @SuppressWarnings("unchecked")
        LambdaQueryWrapper<GisWarningPopup> wrapper =
            (LambdaQueryWrapper<GisWarningPopup>) method.invoke(service, bo);
        return wrapper.getSqlSegment();
    }
}
