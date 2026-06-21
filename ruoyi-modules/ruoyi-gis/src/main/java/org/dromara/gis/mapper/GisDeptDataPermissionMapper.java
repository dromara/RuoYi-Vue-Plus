package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * GIS部门数据权限Mapper基础接口。
 *
 * @param <T> 实体类型
 * @param <V> 视图类型
 * @author Liu Hao
 */
public interface GisDeptDataPermissionMapper<T, V> extends BaseMapperPlus<T, V> {

    /**
     * 分页查询VO列表并应用部门数据权限。
     *
     * @param page    分页对象
     * @param wrapper 查询条件
     * @param <P>     分页返回类型
     * @return 分页结果
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    default <P extends IPage<V>> P selectVoPage(IPage<T> page, Wrapper<T> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    /**
     * 查询VO列表并应用部门数据权限。
     *
     * @param wrapper 查询条件
     * @return VO列表
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    default List<V> selectVoList(Wrapper<T> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    /**
     * 按主键查询实体并应用部门数据权限。
     *
     * @param id 主键
     * @return 实体
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    T selectById(Serializable id);

    /**
     * 按主键集合查询实体并应用部门数据权限。
     *
     * @param idList 主键集合
     * @return 实体列表
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    List<T> selectByIds(@Param(Constants.COLL) Collection<? extends Serializable> idList);

    /**
     * 按主键集合删除并应用部门数据权限。
     *
     * @param idList 主键集合
     * @return 删除行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int deleteByIds(@Param(Constants.COLL) Collection<?> idList);
}
