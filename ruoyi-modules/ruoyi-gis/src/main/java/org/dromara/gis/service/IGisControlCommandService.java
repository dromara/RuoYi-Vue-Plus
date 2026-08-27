package org.dromara.gis.service;

import jakarta.validation.constraints.NotNull;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisControlCommandExecuteBo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteLogVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS远程控制指令Service接口。
 *
 * @author Liu Hao
 */
public interface IGisControlCommandService {

    /**
     * 查询远程控制指令。
     */
    GisControlCommandVo queryById(Long commandId);

    /**
     * 分页查询远程控制指令执行日志，一次执行为一条日志。
     *
     * @param commandId 指令ID
     * @param pageQuery 分页参数
     * @return 控制指令执行日志分页结果
     */
    PageResult<GisControlCommandExecuteLogVo> queryExecuteLogs(Long commandId, PageQuery pageQuery);

    /**
     * 分页查询远程控制指令。
     */
    PageResult<GisControlCommandVo> queryPageList(GisControlCommandBo bo, PageQuery pageQuery);

    /**
     * 查询远程控制指令列表。
     */
    List<GisControlCommandVo> queryList(GisControlCommandBo bo);

    /**
     * 新增远程控制指令。
     */
    Boolean insertByBo(GisControlCommandBo bo);

    /**
     * 修改远程控制指令。
     */
    Boolean updateByBo(GisControlCommandBo bo);

    /**
     * 认证远程控制指令。
     *
     * @param bo 指令标识
     * @return 是否认证成功
     */
    Boolean auth(GisControlCommandBo bo);

    /**
     * 删除远程控制指令。
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 远程控制前置校验。
     */
    Boolean precheck(GisControlCommandBo bo);

    /**
     * 发送远程控制指令。
     *
     * @param commandId 指令ID
     * @return 已记录的控制指令
     */
    GisControlCommandVo send(@NotNull Long commandId);

    /**
     * 按设备SN同步执行远程控制指令，发送后等待设备回执，超过10秒返回超时。
     *
     * @param bo 执行指令请求
     * @return 同步执行结果
     */
    GisControlCommandExecuteResultVo execute(GisControlCommandExecuteBo bo);

    /**
     * 撤销远程控制指令。
     */
    Boolean cancel(Long commandId);

    /**
     * 撤销指定执行日志（Outbox）记录。
     *
     * @param outboxId 执行日志ID
     * @return 是否撤销成功
     */
    Boolean cancelOutbox(Long outboxId);
}
