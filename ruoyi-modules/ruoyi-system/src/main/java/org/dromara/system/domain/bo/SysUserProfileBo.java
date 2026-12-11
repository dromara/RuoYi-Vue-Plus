package org.dromara.system.domain.bo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.dromara.common.core.xss.Xss;

import java.io.Serial;
import java.io.Serializable;

/**
 * 个人信息业务处理
 *
 * @author Michelle.Chung
 */

@Data
@NoArgsConstructor
public class SysUserProfileBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户昵称；不传时保持原值，传入时不能为空白
     */
    @Xss(message = "用户昵称不能包含脚本字符")
    @Pattern(regexp = "(?sU).*\\S.*", message = "用户昵称不能为空白")
    @Size(min = 0, max = 30, message = "用户昵称长度不能超过{max}个字符")
    private String nickName;

    /**
     * 用户邮箱；不传时保持原值，空字符串表示解绑
     */
    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过{max}个字符")
    private String email;

    /**
     * 手机号码；不传时保持原值，空字符串表示解绑
     */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "请输入正确的11位手机号码")
    private String phoneNumber;

    /**
     * 用户性别（0男 1女 2未知）；不传时保持原值
     */
    @Pattern(regexp = "[012]", message = "用户性别只能为0、1或2")
    private String gender;

    /**
     * 头像 OSS ID
     */
    private Long avatar;

    /**
     * 当前登录密码，用于校验修改者身份
     */
    @NotBlank(message = "当前登录密码不能为空")
    private String password;

}
