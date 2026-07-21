package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;

import java.util.List;

/**
 * GIS设备原始数据Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceRawDataService {

    /**
     * 查询设备原始数据详情。
     *
     * @param rawDataId 原始数据ID
     * @return 设备原始数据
     */
    GisDeviceRawDataVo queryById(Long rawDataId);

    /**
     * 分页查询设备原始数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备原始数据分页列表
     */
    PageResult<GisDeviceRawDataVo> queryPageList(GisDeviceRawDataBo bo, PageQuery pageQuery);

    /**
     * 查询设备原始数据列表。
     *
     * @param bo 查询条件
     * @return 设备原始数据列表
     */
    List<GisDeviceRawDataVo> queryList(GisDeviceRawDataBo bo);
}
