package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS MQTT Topic规则Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMqttTopicRuleService {

    /** 查询MQTT Topic规则。 */
    GisMqttTopicRuleVo queryById(Long ruleId);

    /** 分页查询MQTT Topic规则。 */
    PageResult<GisMqttTopicRuleVo> queryPageList(GisMqttTopicRuleBo bo, PageQuery pageQuery);

    /** 查询MQTT Topic规则列表。 */
    List<GisMqttTopicRuleVo> queryList(GisMqttTopicRuleBo bo);

    /** 新增MQTT Topic规则。 */
    Boolean insertByBo(GisMqttTopicRuleBo bo);

    /** 修改MQTT Topic规则。 */
    Boolean updateByBo(GisMqttTopicRuleBo bo);

    /** 修改MQTT Topic规则状态。 */
    Boolean updateStatus(Long ruleId, String status);

    /** 删除MQTT Topic规则。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
