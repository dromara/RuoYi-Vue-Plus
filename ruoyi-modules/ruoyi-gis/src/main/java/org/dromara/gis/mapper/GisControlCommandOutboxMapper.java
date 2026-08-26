package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.vo.GisControlCommandOutboxVo;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS控制指令OutboxMapper接口。 @author Liu Hao
 */
@Mapper
public interface GisControlCommandOutboxMapper extends BaseMapperPlus<GisControlCommandOutbox, GisControlCommandOutboxVo> {
    /**
     * 查询待投递Outbox并使用数据库行锁领取。
     */
    default List<GisControlCommandOutbox> selectPendingForUpdate(LocalDateTime now, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return selectList(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getExecuteStatus, GisControlOutboxStatusEnum.PENDING.getCode())
            .orderByAsc(GisControlCommandOutbox::getOutboxId)
            .last("limit " + safeLimit + " for update skip locked"));
    }

    /**
     * 查询已超过业务截止时间且尚未终结的Outbox。
     */
    default List<GisControlCommandOutbox> selectExpiredForUpdate(LocalDateTime now, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return selectList(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .in(GisControlCommandOutbox::getExecuteStatus,
                GisControlOutboxStatusEnum.PENDING.getCode(), GisControlOutboxStatusEnum.SENT.getCode(),
                GisControlOutboxStatusEnum.WAITING_STATE.getCode())
            .isNotNull(GisControlCommandOutbox::getTimeoutTime)
            .le(GisControlCommandOutbox::getTimeoutTime, now)
            .orderByAsc(GisControlCommandOutbox::getOutboxId)
            .last("limit " + safeLimit + " for update skip locked"));
    }

    /** 查询等待遥测状态确认的控制指令。 */
    default List<GisControlCommandOutbox> selectWaitingForState(Long deviceId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return selectList(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getDeviceId, deviceId)
            .eq(GisControlCommandOutbox::getExecuteStatus, GisControlOutboxStatusEnum.WAITING_STATE.getCode())
            .orderByAsc(GisControlCommandOutbox::getOutboxId)
            .last("limit " + safeLimit));
    }

    /**
     * 查询指定控制指令尚未终结的Outbox记录。
     *
     * @param commandId 控制指令ID
     * @return 尚未终结的Outbox记录，不存在时返回null
     */
    default GisControlCommandOutbox selectActiveByCommandId(Long commandId) {
        if (commandId == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getCommandId, commandId)
            .in(GisControlCommandOutbox::getExecuteStatus,
                GisControlOutboxStatusEnum.PENDING.getCode(), GisControlOutboxStatusEnum.SENT.getCode(),
                GisControlOutboxStatusEnum.WAITING_STATE.getCode())
            .last("limit 1"));
    }

    /**
     * 查询指定控制指令最新一条Outbox记录。
     *
     * @param commandId 控制指令ID
     * @return 最新Outbox记录，不存在时返回null
     */
    default GisControlCommandOutboxVo selectLatestByCommandId(Long commandId) {
        if (commandId == null) {
            return null;
        }
        return selectVoOne(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getCommandId, commandId)
            .orderByDesc(GisControlCommandOutbox::getOutboxId)
            .last("limit 1"));
    }

    /**
     * 查询指定设备最旧一条等待状态确认的Outbox，用于阻止并发控制动作。
     *
     * @param deviceId 监测设备ID
     * @return 等待状态确认的Outbox，不存在时返回null
     */
    default GisControlCommandOutbox selectActiveStateConfirmationByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getDeviceId, deviceId)
            .eq(GisControlCommandOutbox::getExecuteStatus,
                GisControlOutboxStatusEnum.WAITING_STATE.getCode())
            .orderByAsc(GisControlCommandOutbox::getOutboxId)
            .last("limit 1"));
    }

    /**
     * 仅当Outbox仍处于活动状态（PENDING/SENT/WAITING_STATE）时标记超时，
     * 防止超时流程覆盖已被回执或状态确认终结的记录。
     *
     * @param outboxId Outbox记录ID
     * @param lastError 超时原因
     * @return 受影响行数，0表示已被其他流程终结
     */
    default int markTimedOutIfActive(Long outboxId, String lastError) {
        if (outboxId == null) {
            return 0;
        }
        GisControlCommandOutbox update = new GisControlCommandOutbox();
        update.setOutboxId(outboxId);
        update.setExecuteStatus(GisControlOutboxStatusEnum.TIMEOUT.getCode());
        update.setLastError(lastError);
        return update(update, Wrappers.lambdaUpdate(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getOutboxId, outboxId)
            .in(GisControlCommandOutbox::getExecuteStatus,
                GisControlOutboxStatusEnum.PENDING.getCode(),
                GisControlOutboxStatusEnum.SENT.getCode(),
                GisControlOutboxStatusEnum.WAITING_STATE.getCode()));
    }

    /**
     * 仅当Outbox仍处于等待状态确认时写入状态确认终态，防止确认与超时互相覆盖。
     *
     * @param outboxId Outbox记录ID
     * @param targetStatus 目标状态，SUCCESS或FAILED
     * @param resultMessage 状态确认结果说明
     * @param confirmationTime 状态确认完成时间
     * @return 受影响行数，0表示已非等待状态
     */
    default int updateStateConfirmationIfWaiting(Long outboxId, String targetStatus,
                                                 String resultMessage, LocalDateTime confirmationTime) {
        if (outboxId == null) {
            return 0;
        }
        GisControlCommandOutbox update = new GisControlCommandOutbox();
        update.setOutboxId(outboxId);
        update.setExecuteStatus(targetStatus);
        update.setStateConfirmationResult(resultMessage);
        update.setStateConfirmationTime(confirmationTime);
        return update(update, Wrappers.lambdaUpdate(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getOutboxId, outboxId)
            .eq(GisControlCommandOutbox::getExecuteStatus,
                GisControlOutboxStatusEnum.WAITING_STATE.getCode()));
    }

}
