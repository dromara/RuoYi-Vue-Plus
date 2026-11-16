package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisEnterpriseBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 监测设备Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMonitorDeviceService {

    /**
     * 查询监测设备。
     *
     * @param deviceId 设备ID
     * @return 监测设备
     */
    GisMonitorDeviceVo queryById(Long deviceId);

    /**
     * 查询设备关联的排水户（相关企业）。
     * <p>
     * 以拓扑边（ENTERPRISE --RELATED--> MONITOR_DEVICE 反向查询）为主，
     * 合并 gis_device_bind 有效绑定，按排水户去重。
     * </p>
     *
     * @param deviceId 设备ID
     * @return 排水户精简视图列表
     */
    List<GisEnterpriseBriefVo> queryRelatedEnterprises(Long deviceId);

    /**
     * 分页查询监测设备列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 监测设备分页列表
     */
    PageResult<GisMonitorDeviceVo> queryPageList(GisMonitorDeviceBo bo, PageQuery pageQuery);

    /**
     * 查询监测设备列表。
     *
     * @param bo 查询条件
     * @return 监测设备列表
     */
    List<GisMonitorDeviceVo> queryList(GisMonitorDeviceBo bo);

    /**
     * 新增监测设备。
     *
     * @param bo 监测设备
     * @return 是否新增成功
     */
    Boolean insertByBo(GisMonitorDeviceBo bo);

    /**
     * 修改监测设备。
     *
     * @param bo 监测设备
     * @return 是否修改成功
     */
    Boolean updateByBo(GisMonitorDeviceBo bo);

    /**
     * 修改监测设备状态。
     *
     * @param deviceId 设备ID
     * @param status   状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long deviceId, String status);

    /**
     * 人工标记设备健康状态。
     *
     * @param deviceId 设备ID
     * @param healthStatus 健康状态
     * @param reason 状态变更原因
     * @return 是否标记成功
     */
    Boolean markHealthStatus(Long deviceId, String healthStatus, String reason);

    /**
     * 根据最新采集时间刷新设备健康状态。
     *
     * @param deviceId 设备ID
     * @return 是否刷新成功
     */
    Boolean refreshHealthStatus(Long deviceId);

    /**
     * 处理外部设备状态事件。
     *
     * @param deviceCode 设备编号
     * @param healthStatus 健康状态
     * @param eventTime 事件时间
     * @param source 事件来源
     * @return 是否更新成功
     */
    Boolean updateHealthStatusFromExternalEvent(String deviceCode, String healthStatus,
                                                LocalDateTime eventTime, String source);

    /**
     * 批量刷新所有设备健康状态。
     *
     * <p>不含视频设备：视频设备按星流通道列表刷新，见
     * {@code IGisVideoDeviceStatusService#refreshOnlineStatus()}。</p>
     *
     * @return 状态发生变化的设备数量
     */
    int refreshAllHealthStatus();

    /**
     * 校验并批量删除监测设备。
     *
     * @param ids     设备ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
