package org.dromara.system.controller.system;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.system.domain.vo.SysMessageBoxVo;
import org.dromara.system.service.ISysMessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消息记录控制器
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Validated
@RestController
@RequestMapping("/resource/message")
public class SysMessageController extends BaseController {

    private final ISysMessageService messageService;

    /**
     * 查询当前用户消息盒子数据
     *
     * @return 消息盒子数据
     */
    @GetMapping("/box")
    public R<SysMessageBoxVo> getBox() {
        return R.ok(messageService.queryMessageBox(LoginHelper.getUserId()));
    }

    /**
     * 将当前用户指定消息标记为已读，支持单条和当前页批量操作
     *
     * @param messageIds 消息ID列表，最多100条
     * @return 操作结果
     */
    @PutMapping("/read")
    public R<Void> markMessagesRead(@RequestBody @NotEmpty(message = "消息ID不能为空")
                                    @Size(max = 100, message = "一次最多标记100条消息")
                                    List<@NotNull(message = "消息ID不能为空") Long> messageIds) {
        return toAjax(messageService.readMessages(LoginHelper.getUserId(), messageIds));
    }

}
