package org.dromara.gis;

import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.vo.GisChangeLogVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS变更日志VO字段策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisChangeLogVoPolicyTest {

    @Test
    void operationUserNameIsTranslatedFromOperationUserId() throws NoSuchFieldException {
        var field = GisChangeLogVo.class.getDeclaredField("operationUserName");
        var translation = field.getAnnotation(Translation.class);

        assertThat(field.getType()).isEqualTo(String.class);
        assertThat(translation).isNotNull();
        assertThat(translation.type()).isEqualTo(TransConstant.USER_ID_TO_NAME);
        assertThat(translation.mapper()).isEqualTo("operationUserId");
    }
}
