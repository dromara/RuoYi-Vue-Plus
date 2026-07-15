package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisWarningRuleBo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS预警规则Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWarningRuleService {

    /** 查询预警规则。 */
    GisWarningRuleVo queryById(Long ruleId);
    /** 分页查询预警规则。 */
    PageResult<GisWarningRuleVo> queryPageList(GisWarningRuleBo bo, PageQuery pageQuery);
    /** 查询预警规则列表。 */
    List<GisWarningRuleVo> queryList(GisWarningRuleBo bo);
    /** 新增预警规则。 */
    Boolean insertByBo(GisWarningRuleBo bo);
    /** 修改预警规则。 */
    Boolean updateByBo(GisWarningRuleBo bo);
    /** 修改预警规则状态。 */
    Boolean updateStatus(Long ruleId, String status);
    /** 删除预警规则。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
