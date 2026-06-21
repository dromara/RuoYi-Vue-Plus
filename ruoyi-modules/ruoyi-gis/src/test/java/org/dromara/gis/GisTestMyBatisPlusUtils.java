package org.dromara.gis;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

/**
 * GIS测试 MyBatis-Plus 工具。
 *
 * @author Liu Hao
 */
public final class GisTestMyBatisPlusUtils {

    private GisTestMyBatisPlusUtils() {
    }

    /**
     * 初始化实体表信息缓存。
     *
     * @param entityClass 实体类型
     */
    public static void initTableInfo(Class<?> entityClass) {
        if (TableInfoHelper.getTableInfo(entityClass) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), entityClass);
        }
    }
}
