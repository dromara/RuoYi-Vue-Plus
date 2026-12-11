package org.dromara.system.controller.system;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.encrypt.annotation.ApiEncrypt;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.bo.SysUserProfileBo;
import org.dromara.system.domain.vo.ProfileUserVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysSocialService;
import org.dromara.system.service.ISysUserService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 个人信息 业务处理
 *
 * @author Lion Li
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController {

    private final ISysUserService userService;
    private final ISysSocialService socialService;

    /**
     * 获取当前登录用户的个人中心信息。
     *
     * @return 用户信息、角色组和岗位组
     */
    @GetMapping
    public R<ProfileVo> profile() {
        SysUserVo user = userService.selectUserById(LoginHelper.getUserId());
        if (user == null) {
            return R.fail("当前用户不存在");
        }
        String roleGroup = userService.selectUserRoleGroup(user.getUserId());
        String postGroup = userService.selectUserPostGroup(user.getUserId());
        // 单独做一个vo专门给个人中心用 避免数据被脱敏
        ProfileUserVo profileUser = BeanUtil.toBean(user, ProfileUserVo.class);
        ProfileVo profileVo = new ProfileVo(profileUser, roleGroup, postGroup);
        return R.ok(profileVo);
    }

    /**
     * 查询当前登录用户已绑定的第三方账号，仅返回个人中心展示和解绑所需的信息。
     *
     * @return 当前用户的第三方账号绑定列表，不包含授权凭据
     */
    @GetMapping("/social")
    public R<List<ProfileSocialVo>> social() {
        List<ProfileSocialVo> socials = StreamUtils.toList(
            socialService.listByUserId(LoginHelper.getUserId()),
            social -> new ProfileSocialVo(social.getId(), social.getSource(), social.getAvatar(),
                social.getNickName(), social.getUserName(), social.getEmail(), social.getCreateTime()));
        return R.ok(socials);
    }

    /**
     * 修改当前登录用户的个人资料。
     *
     * @param profile 个人资料参数
     * @return 操作结果
     */
    @ApiEncrypt
    @RepeatSubmit
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> updateProfile(@Validated @RequestBody SysUserProfileBo profile) {
        Long userId = LoginHelper.getUserId();
        SysUserVo userVo = userService.selectUserById(userId);
        if (userVo == null) {
            return R.fail("当前用户不存在");
        }
        if (!BCrypt.checkpw(profile.getPassword(), userVo.getPassword())) {
            return R.fail("身份核验密码不正确");
        }
        SysUserBo user = BeanUtil.toBean(profile, SysUserBo.class);
        user.setUserId(userId);
        if (StringUtils.isNotEmpty(user.getPhoneNumber()) && !userService.checkPhoneUnique(user)) {
            return R.fail("该手机号已被其他账号绑定");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(user)) {
            return R.fail("该邮箱已被其他账号绑定");
        }
        int rows = DataPermissionHelper.ignore(() -> userService.updateUserProfile(user));
        if (rows > 0) {
            return R.ok();
        }
        return R.fail("资料保存失败，请稍后重试");
    }

    /**
     * 重置密码
     *
     * @param bo 新旧密码
     * @return 操作结果
     */
    @RepeatSubmit
    @ApiEncrypt
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public R<Void> updatePwd(@Validated @RequestBody SysUserPasswordBo bo) {
        SysUserVo user = userService.selectUserById(LoginHelper.getUserId());
        if (user == null) {
            return R.fail("当前用户不存在");
        }
        String password = user.getPassword();
        if (!BCrypt.checkpw(bo.oldPassword(), password)) {
            return R.fail("修改密码失败，旧密码错误");
        }
        if (BCrypt.checkpw(bo.newPassword(), password)) {
            return R.fail("新密码不能与旧密码相同");
        }
        int rows = DataPermissionHelper.ignore(() -> userService.resetUserPwd(user.getUserId(), BCrypt.hashpw(bo.newPassword())));
        if (rows > 0) {
            return R.ok();
        }
        return R.fail("修改密码异常，请联系管理员");
    }

    /**
     * 用户个人信息
     *
     * @param user      用户信息
     * @param roleGroup 用户所属角色组
     * @param postGroup 用户所属岗位组
     */
    public record ProfileVo(ProfileUserVo user, String roleGroup, String postGroup) {
    }

    /**
     * 个人中心第三方账号绑定信息，用于账号展示和解绑。
     *
     * @param id         绑定记录 ID，用于解绑
     * @param source     第三方平台标识
     * @param avatar     第三方头像地址，平台未提供时为空
     * @param nickName   第三方昵称，平台未提供时为空
     * @param userName   第三方账号名，平台未提供时为空
     * @param email      第三方邮箱，平台未提供时为空
     * @param createTime 绑定时间
     * @author AprilWind
     */
    public record ProfileSocialVo(Long id, String source, String avatar, String nickName,
                                  String userName, String email, LocalDateTime createTime) {
    }

    /**
     * 用户密码修改
     *
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     */
    public record SysUserPasswordBo(
        @NotBlank(message = "旧密码不能为空") String oldPassword,
        @NotBlank(message = "新密码不能为空") String newPassword) {
    }

}
