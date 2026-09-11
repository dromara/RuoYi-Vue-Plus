package org.dromara.system.reference;

import org.dromara.system.api.reference.OssReferenceContributor;
import org.dromara.system.api.reference.OssReferencePoint;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 系统模块 OSS 引用点贡献者。
 *
 * <p>登记系统自身的 ossId 引用：{@code sys_user.avatar}（用户头像，逻辑删除）。</p>
 *
 * @author Liu Hao
 */
@Component
public class SysUserOssReferenceContributor implements OssReferenceContributor {

    /**
     * 用户头像引用点。
     */
    private static final OssReferencePoint USER_AVATAR = new OssReferencePoint(
        "sys_user.avatar",
        "用户头像",
        "sys_user",
        "avatar",
        "del_flag",
        "nick_name"
    );

    /**
     * 声明系统模块的 OSS 引用点。
     *
     * @return 引用点列表
     */
    @Override
    public List<OssReferencePoint> points() {
        return List.of(USER_AVATAR);
    }
}
