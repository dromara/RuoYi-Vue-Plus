package org.dromara.system.service.impl;

import org.dromara.common.core.utils.CopyUtils;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.enums.PushSourceEnum;
import org.dromara.common.core.enums.PushTypeEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.mapper.LambdaCrudChainWrapper;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.push.helper.PushHelper;
import org.dromara.system.api.MessageService;
import org.dromara.system.api.domain.PushPayloadDTO;
import org.dromara.system.domain.SysMessage;
import org.dromara.system.domain.bo.SysMessageQueryBo;
import org.dromara.system.domain.vo.SysMessageBoxVo;
import org.dromara.system.domain.vo.SysMessageVo;
import org.dromara.system.mapper.SysMessageMapper;
import org.dromara.system.service.ISysMessageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;

/**
 * 消息记录服务实现
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Service
public class SysMessageServiceImpl implements ISysMessageService, MessageService {

    /**
     * 消息分类：系统消息
     */
    private static final String CATEGORY_SYSTEM = "system";

    /**
     * 消息分类：通知公告
     */
    private static final String CATEGORY_NOTICE = "notice";

    /**
     * 消息分类：工作流
     */
    private static final String CATEGORY_WORKFLOW = "workflow";

    private static final int BOX_LIMIT = 100;
    private static final String GLOBAL_USER_IDS = "0";

    private final SysMessageMapper messageMapper;

    /**
     * 分页查询当前用户的消息，并按消息分类筛选。
     *
     * @param userId    当前用户ID
     * @param query     查询条件
     * @param pageQuery 分页参数
     * @return 消息分页数据
     */
    @Override
    public PageResult<SysMessageVo> queryPageList(Long userId, SysMessageQueryBo query, PageQuery pageQuery) {
        IPage<SysMessage> page = visibleMessages(userId, query.getCategory()).page(pageQuery.build());
        return PageResult.build(page.getRecords().stream().map(this::buildVo).toList(), page.getTotal());
    }

    /**
     * 查询当前用户消息盒子数据
     * 按系统消息、通知公告、工作流消息分类返回
     *
     * @param userId 用户ID
     * @return 分类消息盒子数据
     */
    @Override
    public SysMessageBoxVo queryMessageBox(Long userId) {
        SysMessageBoxVo box = new SysMessageBoxVo();
        box.setSystemList(selectMessageList(CATEGORY_SYSTEM, userId));
        box.setNoticeList(selectMessageList(CATEGORY_NOTICE, userId));
        box.setWorkflowList(selectMessageList(CATEGORY_WORKFLOW, userId));
        return box;
    }

    /**
     * 发送指定用户文本消息
     *
     * @param userId  目标用户ID
     * @param message 文本消息内容
     */
    @Override
    public void sendMessage(Long userId, String message) {
        PushHelper.sendMessage(userId, buildDefaultMessage(message));
    }

    /**
     * 全局广播文本消息
     *
     * @param message 文本消息内容
     */
    @Override
    public void sendMessage(String message) {
        PushHelper.sendMessage(buildDefaultMessage(message));
    }

    /**
     * 发送指定用户自定义消息体
     *
     * @param userId  目标用户ID
     * @param payload 消息推送体
     */
    @Override
    public void sendMessage(Long userId, PushPayloadDTO payload) {
        PushHelper.sendMessage(userId, payload);
    }

    /**
     * 全局广播自定义消息体
     *
     * @param payload 消息推送体
     */
    @Override
    public void sendMessage(PushPayloadDTO payload) {
        PushHelper.sendMessage(payload);
    }

    /**
     * 批量发布消息给指定用户列表
     *
     * @param userIds 用户ID集合
     * @param payload 消息推送体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishMessage(List<Long> userIds, PushPayloadDTO payload) {
        if (CollUtil.isNotEmpty(userIds)) {
            PushPayloadDTO stored = storeMessage(userIds, payload);
            afterCommit(() -> PushHelper.publishMessage(userIds, stored));
        }
    }

    /**
     * 发布全局广播文本消息
     *
     * @param message 文本消息内容
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishAll(String message) {
        publishAll(buildDefaultMessage(message));
    }

    /**
     * 发布全局广播自定义消息体
     *
     * @param payload 消息推送体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishAll(PushPayloadDTO payload) {
        PushPayloadDTO stored = storeMessage(null, payload);
        afterCommit(() -> PushHelper.publishAll(stored));
    }

    /**
     * 将支持消息盒子的全局消息存入数据库
     *
     * @param payload 消息推送体
     * @return 存储后回填消息ID的消息体；不支持消息盒子时返回原消息体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PushPayloadDTO storeAll(PushPayloadDTO payload) {
        return storeMessage(null, payload);
    }

    /**
     * 将支持消息盒子的指定用户消息存入数据库
     *
     * @param userIds 用户ID集合，为空时不存储
     * @param payload 消息推送体
     * @return 存储后回填消息ID的消息体；用户集合为空或不支持消息盒子时返回原消息体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PushPayloadDTO storeUsers(List<Long> userIds, PushPayloadDTO payload) {
        return CollUtil.isEmpty(userIds) ? payload : storeMessage(userIds, payload);
    }

    /**
     * 为支持消息盒子的消息保存消息记录
     *
     * @param userIds 用户ID集合，为空时表示全局广播
     * @param payload 消息推送体
     * @return 存储后回填消息ID的消息体；不支持消息盒子时返回原消息体
     */
    private PushPayloadDTO storeMessage(List<Long> userIds, PushPayloadDTO payload) {
        if (!supportsMessageBox(payload)) {
            return payload;
        }
        SysMessage message = buildMessage(userIds, payload);
        if (messageMapper.insert(message) == 0) {
            throw new ServiceException("消息保存失败");
        }
        payload.setMessageId(message.getMessageId());
        return payload;
    }

    /**
     * 消息提交后再推送，避免客户端查询到尚未提交的数据。
     */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    /**
     * 每个分类只返回最近 100 条，供客户端维护阅读状态。
     */
    private List<SysMessageVo> selectMessageList(String category, Long userId) {
        return visibleMessages(userId, category).list(new Page<>(1, BOX_LIMIT, false))
            .stream().map(this::buildVo).toList();
    }

    /**
     * 消息盒子与历史分页共用分类、接收范围和排序条件。
     */
    private LambdaCrudChainWrapper<SysMessage, SysMessageVo> visibleMessages(Long userId, String category) {
        return messageMapper.lambda()
            .eq(StringUtils.isNotBlank(category), SysMessage::getCategory, category)
            .and(wrapper -> wrapper.eq(SysMessage::getSendUserIds, GLOBAL_USER_IDS)
                .or().findInSet(userId, SysMessage::getSendUserIds))
            .orderByDesc(SysMessage::getCreateTime, SysMessage::getMessageId);
    }

    /**
     * 构建消息实体（用于数据库存储）
     *
     * @param userIds 接收用户ID集合
     * @param payload 消息推送体
     * @return 系统消息实体
     */
    private SysMessage buildMessage(List<Long> userIds, PushPayloadDTO payload) {
        SysMessage message = new SysMessage();
        // 设置消息ID（无则自动生成）
        message.setMessageId(payload.getMessageId() == null ? IdGeneratorUtil.nextLongId() : payload.getMessageId());
        message.setCategory(resolveCategory(payload));
        message.setType(payload.getType());
        message.setSource(payload.getSource());
        message.setTitle(resolveTitle(payload));
        message.setMessage(payload.getMessage());
        message.setContent(resolveContent(payload));
        message.setDataJson(JsonUtils.toJsonString(payload.getData()));
        message.setPath(payload.getPath());
        // 设置接收人（无则为全局广播）
        message.setSendUserIds(CollUtil.isEmpty(userIds) ? GLOBAL_USER_IDS : StringUtils.joinComma(userIds));
        return message;
    }

    /**
     * 消息实体转换为展示VO
     *
     * @param entity 消息实体
     * @return 消息展示VO
     */
    private SysMessageVo buildVo(SysMessage entity) {
        SysMessageVo vo = CopyUtils.copy(entity, SysMessageVo.class);
        vo.setData(parseData(entity.getDataJson()));
        return vo;
    }

    /**
     * 判断消息是否需要存入消息盒子
     * 仅系统消息、通知消息需要存入
     *
     * @param payload 消息推送体
     * @return 是否支持存入消息盒子
     */
    private boolean supportsMessageBox(PushPayloadDTO payload) {
        if (payload == null) {
            return false;
        }
        // 仅消息/通知类型需要存入，排除LLM大模型消息
        if (StringUtils.equalsAny(payload.getType(), PushTypeEnum.MESSAGE.getType(), PushTypeEnum.NOTICE.getType())) {
            return !StringUtils.equalsAny(payload.getType(), PushTypeEnum.LLM.getType())
                && !StringUtils.equalsAny(payload.getSource(), PushSourceEnum.LLM.getSource());
        }
        return false;
    }

    /**
     * 根据消息类型/来源自动解析消息分类
     *
     * @param payload 消息推送体
     * @return 消息分类（system/notice/workflow）
     */
    private String resolveCategory(PushPayloadDTO payload) {
        if (StringUtils.equalsAny(payload.getType(), PushTypeEnum.NOTICE.getType())
            || StringUtils.equalsAny(payload.getSource(), PushSourceEnum.NOTICE.getSource())) {
            return CATEGORY_NOTICE;
        }
        if (StringUtils.equalsAny(payload.getSource(), PushSourceEnum.WORKFLOW.getSource())) {
            return CATEGORY_WORKFLOW;
        }
        return CATEGORY_SYSTEM;
    }

    /**
     * 根据消息分类自动生成消息标题
     *
     * @param payload 消息推送体
     * @return 消息标题
     */
    private String resolveTitle(PushPayloadDTO payload) {
        return switch (resolveCategory(payload)) {
            case CATEGORY_NOTICE -> "通知公告消息";
            case CATEGORY_WORKFLOW -> "工作流消息";
            default -> "系统消息";
        };
    }

    /**
     * 解析消息内容（从data中提取noticeContent）
     *
     * @param payload 消息推送体
     * @return 消息内容
     */
    private String resolveContent(PushPayloadDTO payload) {
        Object data = payload.getData();
        if (data instanceof Map<?, ?> map) {
            return Convert.toStr(map.get("noticeContent"));
        }
        return null;
    }

    /**
     * 解析JSON数据字符串为对象
     *
     * @param dataJson JSON字符串
     * @return 解析后对象
     */
    private Object parseData(String dataJson) {
        if (StringUtils.isBlank(dataJson)) {
            return null;
        }
        return JsonUtils.parseObject(dataJson, Object.class);
    }

    /**
     * 构建默认格式的消息体
     *
     * @param message 消息内容
     * @return 默认消息体
     */
    private PushPayloadDTO buildDefaultMessage(String message) {
        return PushPayloadDTO.of(PushTypeEnum.MESSAGE, PushSourceEnum.BACKEND, message, null);
    }
}
