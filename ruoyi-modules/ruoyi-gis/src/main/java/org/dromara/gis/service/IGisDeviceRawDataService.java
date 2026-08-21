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

    /**
     * 按设备批量删除上报记录。
     *
     * @param deviceId 设备ID
     * @return 是否删除成功
     */
    Boolean deleteByDeviceId(Long deviceId);

    /**
     * 按接入配置批量删除上报记录。
     *
     * @param accessConfigId 接入配置ID
     * @return 是否删除成功
     */
    Boolean deleteByAccessConfigId(Long accessConfigId);
}
