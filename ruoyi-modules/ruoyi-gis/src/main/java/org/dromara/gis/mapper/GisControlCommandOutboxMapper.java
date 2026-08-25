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
     * 查询指定控制指令的全部Outbox记录，按执行时间倒序。
     *
     * @param commandId 控制指令ID
     * @return Outbox记录列表
     */
    default List<GisControlCommandOutboxVo> selectByCommandId(Long commandId) {
        if (commandId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getCommandId, commandId)
            .orderByDesc(GisControlCommandOutbox::getOutboxId));
    }
}
