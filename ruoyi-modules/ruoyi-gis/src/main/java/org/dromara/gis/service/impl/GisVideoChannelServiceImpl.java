package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisVideoChannel;
import org.dromara.gis.domain.bo.GisVideoChannelBo;
import org.dromara.gis.domain.vo.GisVideoChannelVo;
import org.dromara.gis.enums.GisVideoPlatformTypeEnum;
import org.dromara.gis.mapper.GisVideoChannelMapper;
import org.dromara.gis.service.IGisVideoChannelService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS视频通道Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisVideoChannelServiceImpl implements IGisVideoChannelService {

    private final GisVideoChannelMapper videoChannelMapper;

    /**
     * 查询视频通道。
     *
     * @param channelId 通道ID
     * @return 视频通道
     */
    @Override
    public GisVideoChannelVo queryById(Long channelId) {
        return videoChannelMapper.selectVoById(channelId);
    }

    /**
     * 分页查询视频通道。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 视频通道分页列表
     */
    @Override
    public PageResult<GisVideoChannelVo> queryPageList(GisVideoChannelBo bo, PageQuery pageQuery) {
        Page<GisVideoChannelVo> result = videoChannelMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询视频通道列表。
     *
     * @param bo 查询条件
     * @return 视频通道列表
     */
    @Override
    public List<GisVideoChannelVo> queryList(GisVideoChannelBo bo) {
        return videoChannelMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建视频通道查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisVideoChannel> buildQueryWrapper(GisVideoChannelBo bo) {
        GisVideoChannelBo query = bo == null ? new GisVideoChannelBo() : bo;
        return Wrappers.lambdaQuery(GisVideoChannel.class)
            .eq(query.getDeviceId() != null, GisVideoChannel::getDeviceId, query.getDeviceId())
            .eq(StringUtils.isNotBlank(query.getChannelCode()), GisVideoChannel::getChannelCode, query.getChannelCode())
            .like(StringUtils.isNotBlank(query.getChannelName()), GisVideoChannel::getChannelName, query.getChannelName())
            .eq(StringUtils.isNotBlank(query.getPlatformType()), GisVideoChannel::getPlatformType, query.getPlatformType())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisVideoChannel::getStatus, query.getStatus())
            .orderByAsc(GisVideoChannel::getChannelId);
    }

    /**
     * 新增视频通道。
     *
     * @param bo 视频通道
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisVideoChannelBo bo) {
        GisVideoChannel add = MapstructUtils.convert(bo, GisVideoChannel.class);
        validEntityBeforeSave(add);
        boolean flag = videoChannelMapper.insert(add) > 0;
        if (flag) {
            bo.setChannelId(add.getChannelId());
        }
        return flag;
    }

    /**
     * 修改视频通道。
     *
     * @param bo 视频通道
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisVideoChannelBo bo) {
        GisVideoChannel update = MapstructUtils.convert(bo, GisVideoChannel.class);
        validEntityBeforeSave(update);
        return videoChannelMapper.updateById(update) > 0;
    }

    /**
     * 修改视频通道状态。
     *
     * <p>只更新状态列：列表开关切换只提交主键与状态，若走全量修改会因通道编码与名称必填校验失败，
     * 因此本方法不走保存前的完整实体校验，只校验状态值本身。</p>
     *
     * @param channelId 通道ID
     * @param status 新状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long channelId, String status) {
        GisValidationSupport.validStatus(status);
        GisVideoChannel update = new GisVideoChannel();
        update.setChannelId(channelId);
        update.setStatus(status);
        return videoChannelMapper.updateById(update) > 0;
    }

    /**
     * 删除视频通道。
     *
     * @param ids 通道ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return videoChannelMapper.deleteByIds(ids) > 0;
    }

    /**
     * 获取播放地址。
     *
     * @param channelId 通道ID
     * @return 播放地址
     */
    @Override
    public String getPlayUrl(Long channelId) {
        GisVideoChannel channel = requireEnabledChannel(channelId);
        if (StringUtils.isBlank(channel.getStreamUrl())) {
            throw new ServiceException("视频播放地址未配置");
        }
        return channel.getStreamUrl();
    }

    /**
     * 获取录像回放地址。
     *
     * @param channelId 通道ID
     * @return 录像回放地址
     */
    @Override
    public String getRecordUrl(Long channelId) {
        GisVideoChannel channel = requireEnabledChannel(channelId);
        if (!"0".equals(channel.getRecordSupported())) {
            throw new ServiceException("视频通道不支持录像回放");
        }
        if (StringUtils.isBlank(channel.getStreamUrl())) {
            throw new ServiceException("视频播放地址未配置");
        }
        return channel.getStreamUrl();
    }

    /**
     * 记录云台控制请求。
     *
     * @param channelId 通道ID
     * @param commandPayload 控制参数
     * @return true 表示支持云台控制并已接收，false 表示不支持
     */
    @Override
    public Boolean recordPtzRequest(Long channelId, String commandPayload) {
        GisVideoChannel channel = requireEnabledChannel(channelId);
        return "0".equals(channel.getPtzSupported());
    }

    /**
     * 获取启用的视频通道。
     *
     * @param channelId 通道ID
     * @return 视频通道
     */
    private GisVideoChannel requireEnabledChannel(Long channelId) {
        GisVideoChannel channel = videoChannelMapper.selectById(channelId);
        if (channel == null) {
            throw new ServiceException("视频通道不存在");
        }
        if (!"0".equals(channel.getStatus())) {
            throw new ServiceException("视频通道已禁用");
        }
        return channel;
    }

    /**
     * 保存前校验视频通道。
     *
     * @param entity 视频通道
     */
    private void validEntityBeforeSave(GisVideoChannel entity) {
        if (entity == null) {
            throw new ServiceException("视频通道不能为空");
        }
        if (StringUtils.isBlank(entity.getChannelCode())) {
            throw new ServiceException("通道编码不能为空");
        }
        if (StringUtils.isBlank(entity.getChannelName())) {
            throw new ServiceException("通道名称不能为空");
        }
        if (videoChannelMapper.existsByChannelCode(entity.getChannelCode(), entity.getChannelId())) {
            throw new ServiceException("视频通道编码已存在");
        }
        if (StringUtils.isNotBlank(entity.getPlatformType()) && !GisVideoPlatformTypeEnum.isValid(entity.getPlatformType())) {
            throw new ServiceException("视频平台类型不合法");
        }
        GisValidationSupport.validStatus(entity.getRecordSupported());
        GisValidationSupport.validStatus(entity.getPtzSupported());
        GisValidationSupport.validStatus(entity.getStatus());
    }
}
