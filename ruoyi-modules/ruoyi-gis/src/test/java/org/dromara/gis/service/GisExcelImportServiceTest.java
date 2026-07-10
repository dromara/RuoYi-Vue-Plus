package org.dromara.gis.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.excel.core.DefaultExcelResult;
import org.dromara.gis.enums.GisImportResultStatusEnum;
import org.dromara.gis.service.impl.GisExcelImportServiceImpl;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * GIS Excel导入服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
public class GisExcelImportServiceTest {

    private final GisAuditLogService auditLogService = mock(GisAuditLogService.class);
    private final GisExcelImportService service = new GisExcelImportServiceImpl(auditLogService);

    @Test
    public void importDataReturnsSuccessAnalysisWhenAllRowsImported() {
        DefaultExcelResult<String> result = new DefaultExcelResult<>(List.of("ENT-001", "ENT-002"), List.of());
        AtomicInteger importedCount = new AtomicInteger();

        String analysis = service.importData("enterprise", "企业.xlsx", result, row -> {
            importedCount.incrementAndGet();
            return true;
        }, row -> row);

        assertThat(analysis).isEqualTo("恭喜您，数据已全部导入成功！共 2 条");
        assertThat(importedCount).hasValue(2);
        verify(auditLogService).recordImport(
            "enterprise",
            "企业.xlsx",
            2,
            2,
            0,
            GisImportResultStatusEnum.SUCCESS.getCode(),
            analysis
        );
    }

    @Test
    public void importDataRejectsReadErrorsBeforeWritingRows() {
        DefaultExcelResult<String> result = new DefaultExcelResult<>(List.of("ENT-001"), List.of("第2行数据校验异常: 企业编号不能为空"));
        AtomicInteger importedCount = new AtomicInteger();

        assertThatThrownBy(() -> service.importData("enterprise", "企业.xlsx", result, row -> {
            importedCount.incrementAndGet();
            return true;
        }, row -> row))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("读取失败")
            .hasMessageContaining("第2行数据校验异常: 企业编号不能为空");
        assertThat(importedCount).hasValue(0);
        verify(auditLogService).recordImport(
            "enterprise",
            "企业.xlsx",
            1,
            0,
            1,
            GisImportResultStatusEnum.FAIL.getCode(),
            "读取失败，错误如下：\n第2行数据校验异常: 企业编号不能为空"
        );
    }

    @Test
    public void importDataAggregatesBusinessErrorsWithRowNumberAndLabel() {
        DefaultExcelResult<String> result = new DefaultExcelResult<>(List.of("ENT-001", "ENT-002", "ENT-003"), List.of());

        assertThatThrownBy(() -> service.importData("enterprise", "企业.xlsx", result, row -> {
            if ("ENT-002".equals(row)) {
                throw new ServiceException("企业编号已存在");
            }
            return true;
        }, row -> row))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("很抱歉，导入失败")
            .hasMessageContaining("第3行[ENT-002]导入失败：企业编号已存在");
        verify(auditLogService).recordImport(
            "enterprise",
            "企业.xlsx",
            3,
            0,
            1,
            GisImportResultStatusEnum.FAIL.getCode(),
            "很抱歉，导入失败！共 1 条数据未写入，错误如下：\n1、第3行[ENT-002]导入失败：企业编号已存在"
        );
    }

    @Test
    public void importBatchDataCallsImporterByBatchSize() {
        DefaultExcelResult<String> result = new DefaultExcelResult<>(List.of("ENT-001", "ENT-002", "ENT-003"), List.of());
        AtomicInteger importedBatchCount = new AtomicInteger();
        AtomicInteger importedRowCount = new AtomicInteger();

        String analysis = service.importBatchData("enterprise", "企业.xlsx", result, rows -> {
            importedBatchCount.incrementAndGet();
            importedRowCount.addAndGet(rows.size());
            return true;
        }, row -> row, 2);

        assertThat(analysis).isEqualTo("恭喜您，数据已全部导入成功！共 3 条");
        assertThat(importedBatchCount).hasValue(2);
        assertThat(importedRowCount).hasValue(3);
        verify(auditLogService).recordImport(
            "enterprise",
            "企业.xlsx",
            3,
            3,
            0,
            GisImportResultStatusEnum.SUCCESS.getCode(),
            analysis
        );
    }

    @Test
    public void importBatchDataMarksRowsInFailedBatchAsFailed() {
        DefaultExcelResult<String> result = new DefaultExcelResult<>(List.of("ENT-001", "ENT-002", "ENT-003"), List.of());

        assertThatThrownBy(() -> service.importBatchData("enterprise", "企业.xlsx", result, rows -> {
            if (rows.contains("ENT-003")) {
                throw new ServiceException("批量写入失败");
            }
            return true;
        }, row -> row, 2))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("很抱歉，导入失败")
            .hasMessageContaining("第4行[ENT-003]导入失败：批量写入失败");
        verify(auditLogService).recordImport(
            "enterprise",
            "企业.xlsx",
            3,
            0,
            1,
            GisImportResultStatusEnum.FAIL.getCode(),
            "很抱歉，导入失败！共 1 条数据未写入，错误如下：\n1、第4行[ENT-003]导入失败：批量写入失败"
        );
    }
}
