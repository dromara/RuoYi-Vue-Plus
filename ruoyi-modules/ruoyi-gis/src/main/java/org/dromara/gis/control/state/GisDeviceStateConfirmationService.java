package org.dromara.gis.control.state;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.mqtt.command.GisMqttCommandReplyWaiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * GIS设备状态确认服务。
 *
 * <p>遥测入库后按设备查询等待状态确认的Outbox，调用快照适配器推进最终状态；
 * 终态写入使用旧状态条件更新，影响行数为零时视为已被其他流程终结。</p>
 *
 * @author Liu Hao
 */
@Service
public class GisDeviceStateConfirmationService {

    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisControlCommandMapper commandMapper;
    private final GisDeviceStateConfirmationAdapterRegistry adapterRegistry;
    private final GisMqttCommandReplyWaiter replyWaiter;

    /**
     * 创建设备状态确认服务。
     *
     * @param outboxMapper 控制指令Outbox Mapper
     * @param commandMapper 控制指令Mapper
     * @param adapterRegistry 状态确认适配器注册表
     */
    public GisDeviceStateConfirmationService(GisControlCommandOutboxMapper outboxMapper,
                                             GisControlCommandMapper commandMapper,
                                             GisDeviceStateConfirmationAdapterRegistry adapterRegistry) {
        this(outboxMapper, commandMapper, adapterRegistry, null);
    }

    /**
     * 创建带同步执行通知能力的设备状态确认服务。
     *
     * @param outboxMapper 控制指令Outbox Mapper
     * @param commandMapper 控制指令Mapper
     * @param adapterRegistry 状态确认适配器注册表
     * @param replyWaiter 回执同步等待器
     */
    @Autowired
    public GisDeviceStateConfirmationService(GisControlCommandOutboxMapper outboxMapper,
                                             GisControlCommandMapper commandMapper,
                                             GisDeviceStateConfirmationAdapterRegistry adapterRegistry,
                                             GisMqttCommandReplyWaiter replyWaiter) {
        this.outboxMapper = outboxMapper;
        this.commandMapper = commandMapper;
        this.adapterRegistry = adapterRegistry;
        this.replyWaiter = replyWaiter;
    }

    /**
     * 依据最新标准指标推进设备等待状态确认的指令，返回新写入最终成功状态的Outbox数量。
     *
     * @param deviceId 监测设备ID
     * @param metrics 最新标准指标
     * @param collectTime 指标采集时间
     * @return 终态确认成功条数
     */
    public int confirm(Long deviceId, Map<String, String> metrics, LocalDateTime collectTime) {
        if (deviceId == null || metrics == null || metrics.isEmpty()) {
            return 0;
        }
        List<GisControlCommandOutbox> waiting = outboxMapper.selectWaitingForState(deviceId, 20);
        int confirmedCount = 0;
        for (GisControlCommandOutbox outbox : waiting) {
            GisStateConfirmationResult result = evaluate(outbox, metrics, collectTime);
            if (result == null || result.decision() == GisStateConfirmationResult.GisStateConfirmationDecision.PENDING) {
                continue;
            }
            boolean confirmed = result.decision() == GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED;
            if (!confirmed && !isExpired(outbox)) {
                // 未达到目标状态但尚未超过动作配置超时时间，继续等待下一次遥测。
                continue;
            }
            String targetStatus = confirmed
                ? GisControlOutboxStatusEnum.SUCCESS.getCode()
                : GisControlOutboxStatusEnum.FAILED.getCode();
            int rows = outboxMapper.updateStateConfirmationIfWaiting(
                outbox.getOutboxId(), targetStatus, result.message(), LocalDateTime.now());
            if (rows == 0) {
                continue;
            }
            if (confirmed) {
                confirmedCount++;
            }
            GisControlCommand commandUpdate = new GisControlCommand();
            commandUpdate.setCommandId(outbox.getCommandId());
            commandUpdate.setExecuteStatus(confirmed
                ? GisControlExecuteStatusEnum.SUCCESS.getCode()
                : GisControlExecuteStatusEnum.FAILED.getCode());
            commandUpdate.setExecuteResult(result.message());
            commandUpdate.setFeedbackTime(LocalDateTime.now());
            commandMapper.updateById(commandUpdate);
            notifySyncExecutor(outbox, confirmed, result);
        }
        return confirmedCount;
    }

    /**
     * 判断状态确认是否已超过动作配置的超时时间。
     *
     * <p>进入状态确认阶段时 Outbox 超时时间已顺延为"状态确认开始时间 + 动作配置超时秒数"，
     * 与调度器超时扫描使用同一截止时间；为 null 时防御性视为未超时。</p>
     *
     * @param outbox 等待状态确认的Outbox
     * @return true表示已超过超时时间
     */
    private boolean isExpired(GisControlCommandOutbox outbox) {
        if (outbox == null || outbox.getTimeoutTime() == null) {
            return false;
        }
        return !outbox.getTimeoutTime().isAfter(LocalDateTime.now());
    }

    /**
     * 终态写入成功后通知同步执行接口的第二阶段等待。
     *
     * @param outbox 状态确认完成的Outbox
     * @param confirmed 是否确认成功
     * @param result 状态确认结果
     */
    private void notifySyncExecutor(GisControlCommandOutbox outbox, boolean confirmed,
                                    GisStateConfirmationResult result) {
        if (replyWaiter == null || StringUtils.isBlank(outbox.getMessageId())) {
            return;
        }
        GisControlCommandExecuteResultVo finalResult = new GisControlCommandExecuteResultVo();
        finalResult.setSuccess(confirmed);
        finalResult.setMessageId(outbox.getMessageId());
        finalResult.setExecuteStatus(confirmed
            ? GisControlExecuteStatusEnum.SUCCESS.getCode()
            : GisControlExecuteStatusEnum.FAILED.getCode());
        finalResult.setReason(result.message());
        replyWaiter.completeFinal(outbox.getMessageId(), finalResult, 30);
    }

    /**
     * 按Outbox快照适配器执行状态确认。
     *
     * @param outbox 等待状态确认的Outbox
     * @param metrics 最新标准指标
     * @param collectTime 指标采集时间
     * @return 确认结果，PENDING时返回后由调用方保持等待
     */
    private GisStateConfirmationResult evaluate(GisControlCommandOutbox outbox,
                                                Map<String, String> metrics,
                                                LocalDateTime collectTime) {
        if (StringUtils.isBlank(outbox.getStateConfirmationAdapterCode())) {
            return GisStateConfirmationResult.rejected("状态确认适配器未配置");
        }
        final IGisDeviceStateConfirmationAdapter adapter;
        try {
            adapter = adapterRegistry.getRequired(outbox.getStateConfirmationAdapterCode());
        } catch (ServiceException ex) {
            return GisStateConfirmationResult.rejected(ex.getMessage());
        }
        GisStateConfirmationContext context = new GisStateConfirmationContext(
            outbox.getDeviceId(), outbox.getActionCode(), null,
            outbox.getRequestPayload(), null, metrics, collectTime,
            outbox.getStateConfirmationStartedTime(), outbox.getStateConfirmationRule());
        return adapter.confirm(context);
    }
}
