package org.dromara.system.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.domain.bo.SysBusinessCodeGenerateBo;
import org.dromara.system.domain.bo.SysBusinessCodePreviewBo;
import org.dromara.system.domain.bo.SysBusinessCodeRuleBo;
import org.dromara.system.domain.vo.SysBusinessCodeRuleVo;

import java.util.Collection;
import java.util.List;

/**
 * 系统业务编码规则服务层。
 *
 * @author Liu Hao
 */
public interface ISysBusinessCodeRuleService extends BusinessCodeService {

    /**
     * 查询业务编码规则。
     *
     * @param ruleId 规则ID
     * @return 规则详情
     */
    SysBusinessCodeRuleVo queryById(Long ruleId);

    /**
     * 分页查询业务编码规则。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<SysBusinessCodeRuleVo> queryPageList(SysBusinessCodeRuleBo bo, PageQuery pageQuery);

    /**
     * 查询业务编码规则列表。
     *
     * @param bo 查询条件
     * @return 规则列表
     */
    List<SysBusinessCodeRuleVo> queryList(SysBusinessCodeRuleBo bo);

    /**
     * 新增业务编码规则。
     *
     * @param bo 规则
     * @return 是否成功
     */
    Boolean insertByBo(SysBusinessCodeRuleBo bo);

    /**
     * 修改业务编码规则。
     *
     * @param bo 规则
     * @return 是否成功
     */
    Boolean updateByBo(SysBusinessCodeRuleBo bo);

    /**
     * 修改业务编码规则状态。
     *
     * @param ruleId 规则ID
     * @param status 状态
     * @return 是否成功
     */
    Boolean updateStatus(Long ruleId, String status);

    /**
     * 删除业务编码规则。
     *
     * @param ids     规则ID集合
     * @param isValid 是否校验
     * @return 是否成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 预览业务编码。
     *
     * @param bo 预览请求
     * @return 编码示例
     */
    String previewCode(SysBusinessCodePreviewBo bo);

    /**
     * 正式生成业务编码。
     *
     * @param bo 取号请求
     * @return 业务编码
     */
    String generateCode(SysBusinessCodeGenerateBo bo);
}
