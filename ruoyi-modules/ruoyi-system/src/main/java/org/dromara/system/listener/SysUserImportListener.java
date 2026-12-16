package org.dromara.system.listener;

import org.dromara.common.core.utils.CopyUtils;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HtmlUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.event.AnalysisEventListener;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.ValidatorUtils;
import org.dromara.common.excel.core.ExcelListener;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.vo.SysUserImportVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysUserService;

import java.util.List;

/**
 * 系统用户自定义导入
 *
 * @author Lion Li
 */
@Slf4j
public class SysUserImportListener extends AnalysisEventListener<SysUserImportVo> implements ExcelListener<SysUserImportVo> {

    private static final String NL = "\n";

    private final ISysUserService userService;

    private final String password;

    private final Boolean isUpdateSupport;

    private final Long operUserId;

    private int successNum = 0;
    private int failureNum = 0;
    private final StringBuilder successMsg = new StringBuilder();
    private final StringBuilder failureMsg = new StringBuilder();

    /**
     * 构造用户导入监听器。
     *
     * @param isUpdateSupport 是否允许更新已存在用户
     */
    public SysUserImportListener(Boolean isUpdateSupport) {
        String initPassword = SpringUtils.getBean(ISysConfigService.class).selectConfigByKey("sys.user.initPassword");
        this.userService = SpringUtils.getBean(ISysUserService.class);
        this.password = BCrypt.hashpw(initPassword);
        this.isUpdateSupport = isUpdateSupport;
        this.operUserId = LoginHelper.getUserId();
    }

    /**
     * 逐行处理用户导入数据。
     *
     * @param userVo  导入用户数据
     * @param context Excel 解析上下文
     */
    @Override
    public void invoke(SysUserImportVo userVo, AnalysisContext context) {
        try {
            // 验证是否存在这个用户
            SysUserVo sysUser = userService.selectUserByUserName(userVo.getUserName());
            if (ObjectUtil.isNull(sysUser)) {
                SysUserBo user = CopyUtils.copy(userVo, SysUserBo.class);
                ValidatorUtils.validate(user);
                user.setPassword(password);
                user.setCreateBy(operUserId);
                if (userService.insertUser(user) < 1) {
                    throw new ServiceException("未新增用户记录");
                }
                successNum++;
                successMsg.append(NL).append(successNum).append("、账号 ").append(user.getUserName()).append(" 导入成功");
            } else if (isUpdateSupport) {
                Long userId = sysUser.getUserId();
                SysUserBo user = CopyUtils.copy(userVo, SysUserBo.class);
                user.setUserId(userId);
                ValidatorUtils.validate(user);
                userService.checkUserAllowed(user.getUserId());
                userService.checkUserDataScope(user.getUserId());
                user.setUpdateBy(operUserId);
                if (userService.updateUser(user) < 1) {
                    throw new ServiceException("未更新用户记录");
                }
                successNum++;
                successMsg.append(NL).append(successNum).append("、账号 ").append(user.getUserName()).append(" 更新成功");
            } else {
                failureNum++;
                failureMsg.append(NL).append(failureNum).append("、账号 ").append(sysUser.getUserName()).append(" 已存在");
            }
        } catch (Exception e) {
            failureNum++;
            String msg = NL + failureNum + "、账号 " + HtmlUtil.cleanHtmlTag(userVo.getUserName()) + " 导入失败：";
            String message = e.getMessage();
            if (e instanceof ConstraintViolationException cvException) {
                message = StreamUtils.join(cvException.getConstraintViolations(), ConstraintViolation::getMessage, ", ");
            }
            failureMsg.append(msg).append(message);
            log.error(msg, e);
        }
    }

    /**
     * 所有数据解析完成后的回调。
     *
     * @param context Excel 解析上下文
     */
    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {

    }

    /**
     * 获取用户导入结果。
     *
     * @return Excel 导入结果
     */
    @Override
    public ExcelResult<SysUserImportVo> getExcelResult() {
        return new ExcelResult<>() {

            /**
             * 获取导入结果分析消息。
             *
             * @return 导入结果消息
             */
            @Override
            public String getAnalysis() {
                if (failureNum > 0) {
                    throw new ServiceException("很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：" + failureMsg);
                }
                return "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：" + successMsg;
            }

            /**
             * 获取导入成功数据列表。
             *
             * @return 导入成功数据列表
             */
            @Override
            public List<SysUserImportVo> getList() {
                return null;
            }

            /**
             * 获取导入错误信息列表。
             *
             * @return 导入错误信息列表
             */
            @Override
            public List<String> getErrorList() {
                return null;
            }
        };
    }
}
