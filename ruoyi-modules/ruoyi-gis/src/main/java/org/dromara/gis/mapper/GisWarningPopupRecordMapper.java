package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningPopupRecord;
import org.dromara.gis.domain.vo.GisWarningPopupRecordVo;

import java.util.List;

/**
 * 报警提示窗-预警记录关联Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningPopupRecordMapper
    extends BaseMapperPlus<GisWarningPopupRecord, GisWarningPopupRecordVo> {

    /**
     * 按提示窗查询关联记录，按触发顺序升序。
     *
     * @param popupId 提示窗ID
     * @return 关联列表，不存在时返回空列表
     */
    default List<GisWarningPopupRecord> selectByPopupId(Long popupId) {
        if (popupId == null) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisWarningPopupRecord.class)
            .eq(GisWarningPopupRecord::getPopupId, popupId)
            .orderByAsc(GisWarningPopupRecord::getTriggerTime)
            .orderByAsc(GisWarningPopupRecord::getLinkId));
    }
}
