package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.client.StarStreamClient;
import org.dromara.gis.client.StarStreamException;
import org.dromara.gis.client.StarStreamGbChannel;
import org.dromara.gis.config.StarStreamProperties;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.dromara.gis.service.IGisVideoDeviceStatusService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 视频设备在线状态服务实现。
 *
 * <p>视频设备没有采集数据，按「最新采集时间」判定必然离线；它的在线与否
 * 只能看星流那边有没有在线的通道。因此这里单独走一条判定路径，并在
 * {@code selectAllForHealthStatusRefresh} 里把视频设备排除掉，两条路径互不覆盖。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisVideoDeviceStatusServiceImpl implements IGisVideoDeviceStatusService {

    /**
     * 星流通道在线状态取值。
     */
    private static final String CHANNEL_STATUS_ONLINE = "ONLINE";

    /**
     * 状态变更原因，写入设备状态日志。
     */
    private static final String CHANGE_REASON = "系统定时按星流通道刷新视频设备状态";

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceStatusLogMapper statusLogMapper;
    private final StarStreamClient starStreamClient;
    private final StarStreamProperties properties;
    private final IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService;

    /**
     * 按星流通道列表刷新视频设备的在线状态。
     *
     * <p>刻意**不加** {@code @Transactional}：循环里是外部 HTTP 调用，把整批设备
     * 圈进一个事务会让慢请求长时间占着连接与行锁。单台设备的更新是「改状态 + 写日志」
     * 两条语句，即使中途失败也只影响这一台，下一轮扫描会纠正。</p>
     *
     * @return 状态发生变化的设备数量
     */
    @Override
    public int refreshOnlineStatus() {
        if (!isConfigured()) {
            log.debug("星流视频服务未配置，跳过视频设备在线状态刷新");
            return 0;
        }
        int changedCount = 0;
        for (GisMonitorDevice device : monitorDeviceMapper.selectVideoDevicesForStatusRefresh()) {
            if (refreshDevice(device)) {
                changedCount++;
            }
        }
        return changedCount;
    }

    /**
     * 刷新单台视频设备。
     *
     * @param device 视频设备
     * @return true 表示状态发生变化并已更新
     */
    @Override
    public boolean refreshOnlineStatus(GisMonitorDevice device) {
        if (device == null || device.getDeviceId() == null) {
            return false;
        }
        return refreshDevice(device);
    }

    /**
     * 刷新单台视频设备。
     *
     * @param device 视频设备
     * @return true 表示状态发生变化并已更新
     */
    private boolean refreshDevice(GisMonitorDevice device) {
        String gbDeviceId = StringUtils.trim(device.getDeviceCode());
        String nextStatus;
        if (StringUtils.isBlank(gbDeviceId)) {
            // 没有设备编号就查不到星流通道，这台设备不可能在线。
            nextStatus = GisDeviceHealthStatusEnum.OFFLINE.getCode();
        } else {
            try {
                nextStatus = resolveHealthStatus(starStreamClient.listGbChannels(gbDeviceId));
            } catch (StarStreamException e) {
                // 星流不可达或鉴权失败时保持原状态：一次网络抖动不该把整批摄像机刷成离线。
                log.warn("查询星流通道失败，保留设备原状态: deviceId={}, code={}, msg={}",
                    device.getDeviceId(), gbDeviceId, e.getMessage());
                return false;
            }
        }
        return updateHealthStatus(device, nextStatus);
    }

    /**
     * 按通道列表判定设备健康状态。
     *
     * @param channels 星流通道列表
     * @return 健康状态
     */
    private String resolveHealthStatus(List<StarStreamGbChannel> channels) {
        if (channels == null || channels.isEmpty()) {
            return GisDeviceHealthStatusEnum.OFFLINE.getCode();
        }
        for (StarStreamGbChannel channel : channels) {
            if (CHANNEL_STATUS_ONLINE.equalsIgnoreCase(channel.status())) {
                return GisDeviceHealthStatusEnum.ONLINE.getCode();
            }
        }
        return GisDeviceHealthStatusEnum.OFFLINE.getCode();
    }

    /**
     * 更新设备健康状态并写入状态日志。
     *
     * @param device     视频设备
     * @param nextStatus 目标状态
     * @return true 表示状态发生变化并已更新
     */
    private boolean updateHealthStatus(GisMonitorDevice device, String nextStatus) {
        String beforeStatus = device.getHealthStatus();
        if (Objects.equals(beforeStatus, nextStatus)) {
            return false;
        }
        boolean updated = monitorDeviceMapper
            .updateHealthStatusByIdWithoutDataPermission(device.getDeviceId(), nextStatus) > 0;
        if (!updated) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        insertStatusLog(device.getDeviceId(), beforeStatus, nextStatus, now);
        if (GisDeviceHealthStatusEnum.ONLINE.getCode().equals(nextStatus)) {
            deviceStatusWarningEvaluateService.handleDeviceOnline(device.getDeviceId(), now);
        } else if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(nextStatus)) {
            deviceStatusWarningEvaluateService.handleDeviceOffline(device, now);
        }
        return true;
    }

    /**
     * 写入设备状态变更日志。
     *
     * @param deviceId     设备ID
     * @param beforeStatus 变更前状态
     * @param nextStatus   变更后状态
     * @param changeTime   变更时间
     */
    private void insertStatusLog(Long deviceId, String beforeStatus, String nextStatus, LocalDateTime changeTime) {
        GisDeviceStatusLog statusLog = new GisDeviceStatusLog();
        statusLog.setDeviceId(deviceId);
        statusLog.setBeforeStatus(beforeStatus);
        statusLog.setAfterStatus(nextStatus);
        statusLog.setChangeReason(CHANGE_REASON);
        statusLog.setChangeTime(changeTime);
        statusLogMapper.insert(statusLog);
    }

    /**
     * 星流连接配置是否可用。
     *
     * @return true 表示可以查询通道
     */
    private boolean isConfigured() {
        return Boolean.TRUE.equals(properties.getEnabled())
            && StringUtils.isNotBlank(properties.getBaseUrl())
            && StringUtils.isNotBlank(properties.getApiKey());
    }
}
