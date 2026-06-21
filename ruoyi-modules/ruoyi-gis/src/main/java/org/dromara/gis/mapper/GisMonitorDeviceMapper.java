package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

/**
 * 监测设备Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDeviceMapper extends GisDeptDataPermissionMapper<GisMonitorDevice, GisMonitorDeviceVo> {

    /**
     * 按主键更新监测设备并应用部门数据权限。
     *
     * @param entity 监测设备
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisMonitorDevice entity);

    /**
     * 判断设备编号是否存在。
     *
     * @param deviceCode 设备编号
     * @param excludeId  排除的设备ID
     * @return true 表示存在
     */
    default boolean existsByDeviceCode(String deviceCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMonitorDevice.class)
            .eq(GisMonitorDevice::getDeviceCode, deviceCode)
            .ne(excludeId != null, GisMonitorDevice::getDeviceId, excludeId));
    }
}
