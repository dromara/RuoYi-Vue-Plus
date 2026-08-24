package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisControlCommandVo;

import java.util.List;

/**
 * GIS远程控制指令Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisControlCommandMapper extends BaseMapperPlus<GisControlCommand, GisControlCommandVo> {

    /**
     * 按指令编号判断是否存在。
     *
     * @param commandCode 指令编号
     * @param excludeId 排除的指令ID
     * @return true 表示已存在
     */
    @Select("""
        <script>
        select count(1) > 0
        from gis_control_command
        where command_code = #{commandCode}
        <if test="excludeId != null">
            and command_id != #{excludeId}
        </if>
        </script>
        """)
    boolean existsByCommandCode(@Param("commandCode") String commandCode, @Param("excludeId") Long excludeId);

    /**
     * 查询控制指令实时动态。
     *
     * @param bo 查询条件
     * @return 实时动态
     */
    default List<GisDashboardRealtimeEventVo> selectRecentEvents(GisDashboardQueryBo bo) {
        return selectList(Wrappers.lambdaQuery(GisControlCommand.class)
                .ge(bo != null && bo.getBeginTime() != null, GisControlCommand::getRequestTime, bo == null ? null : bo.getBeginTime())
                .le(bo != null && bo.getEndTime() != null, GisControlCommand::getRequestTime, bo == null ? null : bo.getEndTime())
                .orderByDesc(GisControlCommand::getRequestTime)
                .last("limit 10"))
            .stream()
            .map(command -> event(command))
            .toList();
    }

    /**
     * 转换控制指令事件。
     *
     * @param command 控制指令
     * @return 实时动态
     */
    default GisDashboardRealtimeEventVo event(GisControlCommand command) {
        GisDashboardRealtimeEventVo event = new GisDashboardRealtimeEventVo();
        event.setEventType("CONTROL_COMMAND");
        event.setEventTitle("远程控制指令");
        event.setEventContent(command.getCommandType());
        event.setEventLevel(command.getExecuteStatus());
        event.setEventTime(command.getRequestTime());
        event.setBizId(command.getCommandId());
        return event;
    }
}
