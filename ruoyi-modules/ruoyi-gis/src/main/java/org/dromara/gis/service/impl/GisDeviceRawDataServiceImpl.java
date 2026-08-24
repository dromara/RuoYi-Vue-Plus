package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceRawDataService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS设备原始数据Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceRawDataServiceImpl implements IGisDeviceRawDataService {

    private final GisDeviceRawDataMapper rawDataMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;

    /**
     * 查询设备原始数据详情。
     *
     * @param rawDataId 原始数据ID
     * @return 设备原始数据
     */
    @Override
    public GisDeviceRawDataVo queryById(Long rawDataId) {
        GisDeviceRawDataVo record = rawDataMapper.selectVoById(rawDataId);
        fillRelations(record == null ? List.of() : List.of(record));
        return record;
    }

    /**
     * 分页查询设备原始数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备原始数据分页列表
     */
    @Override
    public PageResult<GisDeviceRawDataVo> queryPageList(GisDeviceRawDataBo bo, PageQuery pageQuery) {
        Page<GisDeviceRawDataVo> result = rawDataMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillRelations(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备原始数据列表。
     *
     * @param bo 查询条件
     * @return 设备原始数据列表
     */
    @Override
    public List<GisDeviceRawDataVo> queryList(GisDeviceRawDataBo bo) {
        List<GisDeviceRawDataVo> records = rawDataMapper.selectVoList(buildQueryWrapper(bo));
        fillRelations(records);
        return records;
    }

    /**
     * 按设备批量删除上报记录。
     *
     * @param deviceId 设备ID
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return false;
        }
        rawDataMapper.delete(Wrappers.lambdaQuery(GisDeviceRawData.class)
            .eq(GisDeviceRawData::getDeviceId, deviceId));
        return true;
    }

    /**
     * 按接入配置批量删除上报记录。
     *
     * @param accessConfigId 接入配置ID
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByAccessConfigId(Long accessConfigId) {
        if (accessConfigId == null) {
            return false;
        }
        rawDataMapper.delete(Wrappers.lambdaQuery(GisDeviceRawData.class)
            .eq(GisDeviceRawData::getAccessConfigId, accessConfigId));
        return true;
    }

    /**
     * 构建设备原始数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceRawData> buildQueryWrapper(GisDeviceRawDataBo bo) {
        GisDeviceRawDataBo query = bo == null ? new GisDeviceRawDataBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisDeviceRawData.class)
            .eq(query.getRawDataId() != null, GisDeviceRawData::getRawDataId, query.getRawDataId())
            .eq(query.getDeviceId() != null, GisDeviceRawData::getDeviceId, query.getDeviceId())
            .eq(query.getAccessConfigId() != null, GisDeviceRawData::getAccessConfigId, query.getAccessConfigId())
            .eq(StringUtils.isNotBlank(query.getProtocolType()), GisDeviceRawData::getProtocolType, query.getProtocolType())
            .eq(StringUtils.isNotBlank(query.getParseStatus()), GisDeviceRawData::getParseStatus, query.getParseStatus())
            .like(StringUtils.isNotBlank(query.getErrorMessage()), GisDeviceRawData::getErrorMessage, query.getErrorMessage())
            .ge(beginTime != null, GisDeviceRawData::getReceiveTime, beginTime)
            .le(endTime != null, GisDeviceRawData::getReceiveTime, endTime)
            .orderByDesc(GisDeviceRawData::getReceiveTime)
            .orderByDesc(GisDeviceRawData::getRawDataId);
    }

    /**
     * 补齐关联响应对象。
     *
     * @param records 原始数据列表
     */
    private void fillRelations(List<GisDeviceRawDataVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        fillDevice(records);
        fillAccessConfig(records);
    }

    /**
     * 补齐监测设备对象。
     *
     * @param records 原始数据列表
     */
    private void fillDevice(List<GisDeviceRawDataVo> records) {
        List<Long> deviceIds = records.stream()
            .map(GisDeviceRawDataVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        if (devices == null || devices.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceBriefVo> deviceMap = devices.stream()
            .map(GisMonitorDeviceBriefVo::from)
            .collect(Collectors.toMap(GisMonitorDeviceBriefVo::getDeviceId, Function.identity(),
                (left, right) -> left));
        records.forEach(item -> item.setDevice(deviceMap.get(item.getDeviceId())));
    }

    /**
     * 补齐接入配置名称。
     *
     * @param records 原始数据列表
     */
    private void fillAccessConfig(List<GisDeviceRawDataVo> records) {
        List<Long> accessConfigIds = records.stream()
            .map(GisDeviceRawDataVo::getAccessConfigId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (accessConfigIds.isEmpty()) {
            return;
        }
        List<GisDeviceAccessConfigVo> accessConfigs = accessConfigMapper.selectVoByIds(accessConfigIds);
        if (accessConfigs == null || accessConfigs.isEmpty()) {
            return;
        }
        Map<Long, String> accessConfigNameMap = accessConfigs.stream()
            .collect(Collectors.toMap(GisDeviceAccessConfigVo::getConfigId, GisDeviceAccessConfigVo::getConfigName,
                (left, right) -> left));
        records.forEach(item -> item.setAccessConfigName(accessConfigNameMap.get(item.getAccessConfigId())));
    }
}
