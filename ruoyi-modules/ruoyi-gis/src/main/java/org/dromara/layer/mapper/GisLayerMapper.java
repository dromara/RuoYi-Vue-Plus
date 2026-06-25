package org.dromara.layer.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.domain.vo.GisLayerVo;

/**
 * GIS 图层发布配置 Mapper。
 *
 * @author gssong
 */
@Mapper
public interface GisLayerMapper extends BaseMapperPlus<GisLayer, GisLayerVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "create_dept"),
        @DataColumn(key = "userName", value = "create_by")
    })
    default Page<GisLayerVo> page(Page<GisLayer> page, LambdaQueryWrapper<GisLayer> queryWrapper) {
        return this.selectVoPage(page, queryWrapper);
    }
}
