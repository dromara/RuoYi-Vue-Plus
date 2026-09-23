package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisVideoChannelBo;
import org.dromara.gis.domain.vo.GisVideoChannelVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS视频通道Service接口。
 *
 * @author Liu Hao
 */
public interface IGisVideoChannelService {

    /** 查询视频通道。 */
    GisVideoChannelVo queryById(Long channelId);
    /** 分页查询视频通道。 */
    PageResult<GisVideoChannelVo> queryPageList(GisVideoChannelBo bo, PageQuery pageQuery);
    /** 查询视频通道列表。 */
    List<GisVideoChannelVo> queryList(GisVideoChannelBo bo);
    /** 新增视频通道。 */
    Boolean insertByBo(GisVideoChannelBo bo);
    /** 修改视频通道。 */
    Boolean updateByBo(GisVideoChannelBo bo);
    /** 修改视频通道状态。 */
    Boolean updateStatus(Long channelId, String status);

    /** 删除视频通道。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
    /** 获取播放地址。 */
    String getPlayUrl(Long channelId);
    /** 获取录像回放地址。 */
    String getRecordUrl(Long channelId);
    /** 记录云台控制请求。 */
    Boolean recordPtzRequest(Long channelId, String commandPayload);
}
