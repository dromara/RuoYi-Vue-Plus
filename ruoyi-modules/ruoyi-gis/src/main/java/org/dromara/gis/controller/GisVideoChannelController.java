package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisVideoChannelBo;
import org.dromara.gis.domain.vo.GisVideoChannelListVo;
import org.dromara.gis.domain.vo.GisVideoChannelVo;
import org.dromara.gis.domain.vo.GisVideoLiveVo;
import org.dromara.gis.service.IGisVideoChannelService;
import org.dromara.gis.service.IGisVideoLiveService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GIS视频通道控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/video-channel")
public class GisVideoChannelController extends BaseController {

    private final IGisVideoChannelService videoChannelService;

    private final IGisVideoLiveService videoLiveService;

    /** 查询视频通道列表。 */
    @SaCheckPermission("gis:videoChannel:list")
    @GetMapping("/list")
    public R<PageResult<GisVideoChannelVo>> list(GisVideoChannelBo bo, PageQuery pageQuery) {
        return R.ok(videoChannelService.queryPageList(bo, pageQuery));
    }

    /** 查询视频通道详情。 */
    @SaCheckPermission("gis:videoChannel:query")
    @GetMapping("/{channelId}")
    public R<GisVideoChannelVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long channelId) {
        return R.ok(videoChannelService.queryById(channelId));
    }

    /** 新增视频通道。 */
    @SaCheckPermission("gis:videoChannel:add")
    @Log(title = "视频通道", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisVideoChannelBo bo) {
        return toAjax(videoChannelService.insertByBo(bo));
    }

    /** 修改视频通道。 */
    @SaCheckPermission("gis:videoChannel:edit")
    @Log(title = "视频通道", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisVideoChannelBo bo) {
        return toAjax(videoChannelService.updateByBo(bo));
    }

    /** 修改视频通道状态。 */
    @SaCheckPermission("gis:videoChannel:edit")
    @Log(title = "视频通道", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> status(@RequestBody GisVideoChannelBo bo) {
        return toAjax(videoChannelService.updateStatus(bo.getChannelId(), bo.getStatus()));
    }

    /** 删除视频通道。 */
    @SaCheckPermission("gis:videoChannel:remove")
    @Log(title = "视频通道", businessType = BusinessType.DELETE)
    @DeleteMapping("/{channelIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] channelIds) {
        return toAjax(videoChannelService.deleteWithValidByIds(List.of(channelIds), true));
    }

    /** 获取播放地址。 */
    @SaCheckPermission("gis:videoChannel:query")
    @GetMapping("/{channelId}/play-url")
    public R<String> playUrl(@PathVariable Long channelId) {
        return R.ok(videoChannelService.getPlayUrl(channelId));
    }

    /** 按设备查询星流视频通道列表（不含播放地址与令牌）。 */
    @SaCheckPermission("gis:videoChannel:query")
    @GetMapping("/device/{deviceId}/channels")
    public R<GisVideoChannelListVo> deviceChannels(
        @NotNull(message = "设备主键不能为空") @PathVariable Long deviceId) {
        return R.ok(videoLiveService.queryDeviceChannels(deviceId));
    }

    /** 按设备与通道查询星流直播地址（webrtc / wsflv / httpflv）。 */
    @SaCheckPermission("gis:videoChannel:query")
    @GetMapping("/device/{deviceId}/channels/{channelCode}/live")
    public ResponseEntity<R<GisVideoLiveVo>> channelLive(
        @NotNull(message = "设备主键不能为空") @PathVariable Long deviceId,
        @NotEmpty(message = "通道编码不能为空") @PathVariable String channelCode) {
        // 响应里带拉流令牌，禁止浏览器与中间代理缓存。
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(R.ok(videoLiveService.queryChannelLive(deviceId, channelCode)));
    }

    /** 获取录像回放地址。 */
    @SaCheckPermission("gis:videoChannel:query")
    @GetMapping("/{channelId}/record-url")
    public R<String> recordUrl(@PathVariable Long channelId) {
        return R.ok(videoChannelService.getRecordUrl(channelId));
    }

    /** 记录云台控制请求。 */
    @SaCheckPermission("gis:videoChannel:ptz")
    @Log(title = "视频通道云台控制", businessType = BusinessType.OTHER)
    @RepeatSubmit
    @PostMapping("/{channelId}/ptz")
    public R<Boolean> ptz(@PathVariable Long channelId, @RequestBody String commandPayload) {
        return R.ok(videoChannelService.recordPtzRequest(channelId, commandPayload));
    }
}
