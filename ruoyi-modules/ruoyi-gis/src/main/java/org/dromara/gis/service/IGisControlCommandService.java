package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.vo.GisControlCommandProgressVo;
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
     * 查询远程控制指令投递与回执进度。
     *
     * @param commandId 指令ID
     * @return 控制指令进度
     */
    GisControlCommandProgressVo queryProgress(Long commandId);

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
     */
    GisControlCommandVo send(GisControlCommandBo bo);

    /**
     * 撤销远程控制指令。
     */
    Boolean cancel(Long commandId);
}
