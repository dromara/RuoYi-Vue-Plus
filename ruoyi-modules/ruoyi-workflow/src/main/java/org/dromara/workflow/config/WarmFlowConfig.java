package org.dromara.workflow.config;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.warm.flow.ui.service.DesignerAuthHandler;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * WarmFlow 工作流配置入口，在工作流开关开启时注册相关组件。
 *
 * @author may
 */
@ConditionalOnEnable
@Configuration
public class WarmFlowConfig {

    /**
     * 设计器沿用系统登录态。
     */
    @Bean
    public DesignerAuthHandler designerAuthHandler() {
        return StpUtil::isLogin;
    }
}

