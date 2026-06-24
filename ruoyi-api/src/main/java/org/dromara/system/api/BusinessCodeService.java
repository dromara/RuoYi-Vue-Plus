package org.dromara.system.api;

import java.util.Map;

/**
 * 通用业务编码服务。
 *
 * @author Liu Hao
 */
public interface BusinessCodeService {

    /**
     * 预览业务编码，不推进流水号。
     *
     * @param businessType 业务类型
     * @param fieldValues  业务字段值
     * @return 编码示例
     */
    String previewCode(String businessType, Map<String, Object> fieldValues);

    /**
     * 生成业务编码，并推进流水号。
     *
     * @param businessType 业务类型
     * @param fieldValues  业务字段值
     * @return 业务编码
     */
    String generateCode(String businessType, Map<String, Object> fieldValues);
}
