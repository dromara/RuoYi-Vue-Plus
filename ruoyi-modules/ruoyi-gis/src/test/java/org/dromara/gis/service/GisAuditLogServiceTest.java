package org.dromara.gis.service;

import org.dromara.gis.domain.GisChangeLog;
import org.dromara.gis.domain.GisExportLog;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisExportResultStatusEnum;
import org.dromara.gis.mapper.GisChangeLogMapper;
import org.dromara.gis.mapper.GisExportLogMapper;
import org.dromara.gis.mapper.GisImportLogMapper;
import org.dromara.gis.service.impl.GisAuditLogServiceImpl;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * GIS审计日志服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
public class GisAuditLogServiceTest {

    private final GisImportLogMapper importLogMapper = mock(GisImportLogMapper.class);
    private final GisExportLogMapper exportLogMapper = mock(GisExportLogMapper.class);
    private final GisChangeLogMapper changeLogMapper = mock(GisChangeLogMapper.class);
    private final GisAuditLogService service = new GisAuditLogServiceImpl(
        importLogMapper,
        exportLogMapper,
        changeLogMapper,
        JsonMapper.builder().build()
    );

    @Test
    public void recordExportPersistsConditionAndResultStatus() {
        service.recordExport("enterprise", Map.of("enterpriseName", "测试企业"), 3, GisExportResultStatusEnum.SUCCESS.getCode(), "导出成功");

        var captor = forClass(GisExportLog.class);
        verify(exportLogMapper).insert(captor.capture());
        GisExportLog log = captor.getValue();
        assertThat(log.getExportType()).isEqualTo("enterprise");
        assertThat(log.getExportCondition()).contains("测试企业");
        assertThat(log.getExportCount()).isEqualTo(3);
        assertThat(log.getResultStatus()).isEqualTo(GisExportResultStatusEnum.SUCCESS.getCode());
        assertThat(log.getExportTime()).isNotNull();
    }

    @Test
    public void recordChangePersistsBeforeAndAfterSnapshot() {
        service.recordChange(
            GisChangeBizTypeEnum.ENTERPRISE,
            11L,
            GisChangeOperationTypeEnum.UPDATE,
            Map.of("enterpriseName", "旧企业"),
            Map.of("enterpriseName", "新企业"),
            "修改企业基础信息"
        );

        var captor = forClass(GisChangeLog.class);
        verify(changeLogMapper).insert(captor.capture());
        GisChangeLog log = captor.getValue();
        assertThat(log.getBizType()).isEqualTo(GisChangeBizTypeEnum.ENTERPRISE.getCode());
        assertThat(log.getBizId()).isEqualTo(11L);
        assertThat(log.getOperationType()).isEqualTo(GisChangeOperationTypeEnum.UPDATE.getCode());
        assertThat(log.getBeforeContent()).contains("旧企业");
        assertThat(log.getAfterContent()).contains("新企业");
        assertThat(log.getOperationTime()).isNotNull();
    }
}
