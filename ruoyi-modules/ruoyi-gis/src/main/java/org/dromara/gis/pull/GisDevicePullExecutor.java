package org.dromara.gis.pull;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceCollectResultStatusEnum;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricSourceFieldIndex;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * 设备主动拉取执行器。
 *
 * <p>本类只做编排，不做协议细节：把「到期的采集任务」按接入配置收敛，
 * 每个接入配置**只调用适配器一次**，再把返回的读数按设备编号扇出写入。</p>
 *
 * <p>为什么必须收敛：{@code gis_device_collect_task.device_id} 是 NOT NULL，
 * 即「一设备一任务」。若逐任务抓取，49 个站点就是 49 次请求/分钟；
 * 而目标平台是县级政务系统，没有 SLA 也没有频率承诺。保留一设备一任务
 * 是为了能直接看出「哪个站点在掉数」，抓取去重只是执行器的内部细节。</p>
 *
 * <p>任务备注（{@code remark}）在每次采集后被改写为最近一次的结果说明，
 * 包含失败原因或未匹配站点；这样「平台挂了」和「我们没配好站点」在运维视图里可区分。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisDevicePullExecutor {

    /**
     * 来源字段归一化函数，必须与指标配置匹配时使用的口径一致。
     */
    private static final UnaryOperator<String> SOURCE_FIELD_NORMALIZER = value -> value.toUpperCase(Locale.ROOT);

    /**
     * 采集间隔缺失或非法时的兜底值，单位秒。
     */
    private static final int DEFAULT_INTERVAL_SECONDS = 60;

    /**
     * 任务备注最大长度，避免平台返回内容撑爆列。
     */
    private static final int REMARK_MAX_LENGTH = 500;

    private final GisDeviceCollectTaskMapper collectTaskMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisDevicePullAdapterRegistry adapterRegistry;
    private final IGisMonitorDataWriteService monitorDataWriteService;

    /**
     * 扫描并执行全部到期的主动拉取任务。
     *
     * @return 本轮处理的任务数量
     */
    public int executeDueTasks() {
        LocalDateTime now = LocalDateTime.now();
        List<GisDeviceCollectTaskVo> dueTasks = collectTaskMapper.selectDuePullTasks(now);
        if (dueTasks == null || dueTasks.isEmpty()) {
            return 0;
        }
        Map<Long, List<GisDeviceCollectTaskVo>> groups = new LinkedHashMap<>();
        for (GisDeviceCollectTaskVo task : dueTasks) {
            if (task == null || task.getTaskId() == null) {
                continue;
            }
            if (task.getAccessConfigId() == null) {
                finish(task, GisDeviceCollectResultStatusEnum.FAILED, "采集任务未指定接入配置", now);
                continue;
            }
            groups.computeIfAbsent(task.getAccessConfigId(), key -> new ArrayList<>()).add(task);
        }
        groups.forEach((accessConfigId, tasks) -> executeGroupSafely(accessConfigId, tasks, now));
        return dueTasks.size();
    }

    /**
     * 手动执行单个采集任务。
     *
     * <p>只有这一个任务会回写结果，但抓取仍按其接入配置执行一次，
     * 即「按接入配置收敛」的约束在手动触发时同样成立。</p>
     *
     * @param taskId 任务ID
     * @return 采集结果摘要
     */
    public GisDevicePullResult executeTask(Long taskId) {
        GisDeviceCollectTaskVo task = collectTaskMapper.selectVoById(taskId);
        if (task == null) {
            throw new ServiceException("设备采集任务不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (task.getAccessConfigId() == null) {
            String message = "采集任务未指定接入配置";
            finish(task, GisDeviceCollectResultStatusEnum.FAILED, message, now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), message);
        }
        return executeGroupSafely(task.getAccessConfigId(), List.of(task), now);
    }

    /**
     * 执行一个接入配置的采集，异常兜底避免影响同轮次的其他接入配置。
     *
     * @param accessConfigId 接入配置ID
     * @param tasks          该接入配置下本轮待执行的任务
     * @param now            本轮时刻
     * @return 采集结果摘要
     */
    private GisDevicePullResult executeGroupSafely(Long accessConfigId, List<GisDeviceCollectTaskVo> tasks,
                                                   LocalDateTime now) {
        try {
            return executeGroup(accessConfigId, tasks, now);
        } catch (RuntimeException e) {
            log.error("主动拉取执行异常，接入配置ID：{}", accessConfigId, e);
            String message = "主动拉取执行异常：" + rootMessage(e);
            failAll(tasks, message, now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), message);
        }
    }

    /**
     * 执行一个接入配置的采集：单次抓取 + 按设备扇出 + 逐任务回写结果。
     *
     * @param accessConfigId 接入配置ID
     * @param tasks          该接入配置下本轮待执行的任务
     * @param now            本轮时刻
     * @return 采集结果摘要
     */
    private GisDevicePullResult executeGroup(Long accessConfigId, List<GisDeviceCollectTaskVo> tasks,
                                             LocalDateTime now) {
        GisDeviceAccessConfigVo accessConfig = accessConfigMapper.selectVoById(accessConfigId);
        if (accessConfig == null) {
            String message = "设备接入配置不存在或已删除";
            failAll(tasks, message, now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), message);
        }
        Map<Long, GisMonitorDeviceVo> devices = loadDevices(tasks);
        IGisDevicePullAdapter adapter;
        try {
            adapter = adapterRegistry.getRequired(accessConfig.getProtocolType());
        } catch (ServiceException e) {
            failAll(tasks, e.getMessage(), now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), e.getMessage());
        }

        List<GisDevicePullReading> readings;
        try {
            readings = adapter.fetch(new GisDevicePullContext(accessConfig, List.copyOf(devices.values())));
        } catch (GisDevicePullPlatformException e) {
            log.warn("【污染源在线监测平台】平台侧故障，接入配置 {}（协议 {}）：{}", accessConfig.getConfigCode(), adapter.code(), e.getMessage());
            failAll(tasks, e.getMessage(), now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("【污染源在线监测平台】主动拉取失败，接入配置 {}（协议 {}）", accessConfig.getConfigCode(), adapter.code(), e);
            String message = "主动拉取失败：" + rootMessage(e);
            failAll(tasks, message, now);
            return new GisDevicePullResult(GisDeviceCollectResultStatusEnum.FAILED.getCode(), 0, List.of(), message);
        }
        if (readings == null) {
            readings = List.of();
        }

        Map<String, GisDevicePullReading> readingByDeviceCode = new LinkedHashMap<>();
        List<String> unmatchedSites = new ArrayList<>();
        Map<String, GisMonitorDeviceVo> deviceByCode = new LinkedHashMap<>();
        devices.values().forEach(device -> {
            if (StringUtils.isNotBlank(device.getDeviceCode())) {
                deviceByCode.putIfAbsent(device.getDeviceCode(), device);
            }
        });
        for (GisDevicePullReading reading : readings) {
            if (reading == null) {
                continue;
            }
            GisMonitorDeviceVo device = matchDevice(reading, deviceByCode);
            if (device == null) {
                unmatchedSites.add(StringUtils.defaultIfBlank(reading.siteKey(), "未知站点"));
                continue;
            }
            readingByDeviceCode.putIfAbsent(device.getDeviceCode(), reading);
        }
        String unmatchedNote = unmatchedSites.isEmpty()
            ? null
            : "平台返回了未配置的站点：" + String.join("、", unmatchedSites);

        int writtenCount = 0;
        for (GisDeviceCollectTaskVo task : tasks) {
            GisMonitorDeviceVo device = devices.get(task.getDeviceId());
            if (device == null) {
                finish(task, GisDeviceCollectResultStatusEnum.PARTIAL_SUCCESS,
                    joinNote("采集任务未关联到监测设备", unmatchedNote), now);
                continue;
            }
            GisDevicePullReading reading = readingByDeviceCode.get(device.getDeviceCode());
            if (reading == null) {
                finish(task, GisDeviceCollectResultStatusEnum.PARTIAL_SUCCESS,
                    joinNote("平台响应中未包含该站点", unmatchedNote), now);
                continue;
            }
            int written = writeReadings(device, reading);
            writtenCount += written;
            if (written > 0) {
                finish(task, GisDeviceCollectResultStatusEnum.SUCCESS, "采集成功，写入 " + written + " 项指标值", now);
            } else {
                finish(task, GisDeviceCollectResultStatusEnum.PARTIAL_SUCCESS,
                    joinNote("平台未返回可识别的指标值", unmatchedNote), now);
            }
        }

        String status = unmatchedSites.isEmpty()
            ? GisDeviceCollectResultStatusEnum.SUCCESS.getCode()
            : GisDeviceCollectResultStatusEnum.PARTIAL_SUCCESS.getCode();
        log.info("【污染源在线监测平台】主动拉取完成，接入配置 {}，站点 {} 个，写入 {} 项指标值，未匹配站点 {} 个",
            accessConfig.getConfigCode(), readings.size(), writtenCount, unmatchedSites.size());
        return new GisDevicePullResult(status, writtenCount, unmatchedSites, unmatchedNote);
    }

    /**
     * 在一批设备中按候选编码匹配站点。
     *
     * <p>候选顺序由适配器给出，通常是「企业编码_排放口」在前、「企业编码」在后。
     * 这样单排放口站点即使平台改了排放口名也仍能落在同一个设备上，
     * 不会因为名称变化直接断链。</p>
     *
     * @param reading       站点读数
     * @param deviceByCode  设备编号索引
     * @return 匹配到的设备，无匹配时返回 null
     */
    private GisMonitorDeviceVo matchDevice(GisDevicePullReading reading, Map<String, GisMonitorDeviceVo> deviceByCode) {
        for (String candidate : reading.deviceCodeCandidates()) {
            GisMonitorDeviceVo device = deviceByCode.get(candidate);
            if (device != null) {
                return device;
            }
        }
        return null;
    }

    /**
     * 按来源字段把读数中的指标值逐条写入。
     *
     * <p>复用既有的「来源字段 → 指标配置」索引，取值逻辑只有一处实现。</p>
     *
     * @param device  监测设备
     * @param reading 站点读数
     * @return 成功写入的条数
     */
    private int writeReadings(GisMonitorDeviceVo device, GisDevicePullReading reading) {
        List<GisDeviceMetricConfigVo> metrics = Optional.ofNullable(
            metricConfigCacheService.selectEnabledByDeviceBrandModel(device).getItems()
        ).orElse(List.of());
        Map<String, GisDeviceMetricConfigVo> metricIndex = GisMetricSourceFieldIndex.build(metrics, SOURCE_FIELD_NORMALIZER);
        if (metricIndex.isEmpty()) {
            log.warn("设备 {} 未配置启用的指标，跳过写入", device.getDeviceCode());
            return 0;
        }
        Map<String, String> values = normalizeSourceFields(reading.metricValues());
        int written = 0;
        for (Map.Entry<String, GisDeviceMetricConfigVo> entry : metricIndex.entrySet()) {
            String value = values.get(entry.getKey());
            if (StringUtils.isBlank(value)) {
                continue;
            }
            try {
                monitorDataWriteService.write(buildWriteBo(device, entry.getValue(), value, reading));
                written++;
            } catch (RuntimeException e) {
                log.warn("指标写入失败，设备 {}，指标 {}：{}",
                    device.getDeviceCode(), entry.getValue().getMetricCode(), rootMessage(e));
            }
        }
        return written;
    }

    /**
     * 归一化读数中的来源字段键。
     *
     * @param metricValues 原始指标值
     * @return 归一化后的指标值
     */
    private Map<String, String> normalizeSourceFields(Map<String, String> metricValues) {
        Map<String, String> normalized = new LinkedHashMap<>();
        metricValues.forEach((key, value) -> {
            if (StringUtils.isNotBlank(key)) {
                normalized.putIfAbsent(SOURCE_FIELD_NORMALIZER.apply(key.trim()), value);
            }
        });
        return normalized;
    }

    /**
     * 构建统一监测数据写入对象。
     *
     * @param device  监测设备
     * @param metric  指标配置
     * @param value   指标值
     * @param reading 站点读数
     * @return 写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(GisMonitorDeviceVo device, GisDeviceMetricConfigVo metric,
                                               String value, GisDevicePullReading reading) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricConfigId(metric.getMetricConfigId());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(value);
        bo.setMetricUnit(metric.getUnit());
        bo.setCollectTime(reading.sampleTime());
        bo.setSourceType(GisMonitorDataSourceTypeEnum.HTTP.getCode());
        bo.setRemark("主动拉取：" + reading.siteKey());
        return bo;
    }

    /**
     * 加载任务关联的监测设备。
     *
     * @param tasks 采集任务
     * @return 设备ID到设备的映射
     */
    private Map<Long, GisMonitorDeviceVo> loadDevices(Collection<GisDeviceCollectTaskVo> tasks) {
        List<Long> deviceIds = tasks.stream()
            .map(GisDeviceCollectTaskVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return Map.of();
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        Map<Long, GisMonitorDeviceVo> result = new LinkedHashMap<>();
        if (devices != null) {
            devices.stream()
                .filter(device -> device != null && device.getDeviceId() != null)
                .forEach(device -> result.putIfAbsent(device.getDeviceId(), device));
        }
        return result;
    }

    /**
     * 把全部任务置为失败。
     *
     * @param tasks   采集任务
     * @param message 失败原因
     * @param now     本轮时刻
     */
    private void failAll(Collection<GisDeviceCollectTaskVo> tasks, String message, LocalDateTime now) {
        tasks.forEach(task -> finish(task, GisDeviceCollectResultStatusEnum.FAILED, message, now));
    }

    /**
     * 回写单次采集结果。
     *
     * <p>{@code next_collect_time} 基于当前时刻推进而非上次采集时刻：
     * 调度器停摆一段时间后恢复时，不会因为堆积的历史到期时间而连续补跑。</p>
     *
     * @param task   采集任务
     * @param status 采集结果状态
     * @param remark 结果说明
     * @param now    本轮时刻
     */
    private void finish(GisDeviceCollectTaskVo task, GisDeviceCollectResultStatusEnum status, String remark,
                        LocalDateTime now) {
        if (task == null || task.getTaskId() == null) {
            return;
        }
        Integer interval = task.getCollectInterval();
        int seconds = interval == null || interval <= 0 ? DEFAULT_INTERVAL_SECONDS : interval;
        collectTaskMapper.updateCollectResult(
            task.getTaskId(),
            now,
            now.plusSeconds(seconds),
            status.getCode(),
            StringUtils.substring(remark, 0, REMARK_MAX_LENGTH)
        );
    }

    /**
     * 拼接结果说明。
     *
     * @param main 主说明
     * @param note 附加说明，可为空
     * @return 拼接后的说明
     */
    private String joinNote(String main, String note) {
        return StringUtils.isBlank(note) ? main : main + "；" + note;
    }

    /**
     * 提取异常链中最初可读的失败原因。
     *
     * @param throwable 异常
     * @return 失败原因
     */
    private String rootMessage(Throwable throwable) {
        String message = throwable.getMessage();
        return StringUtils.defaultIfBlank(message, throwable.getClass().getSimpleName());
    }
}
