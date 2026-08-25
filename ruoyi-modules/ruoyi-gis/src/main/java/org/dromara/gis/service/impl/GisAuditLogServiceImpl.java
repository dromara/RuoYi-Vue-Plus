package org.dromara.gis.service.impl;

import cn.dev33.satoken.exception.NotLoginException;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisChangeLog;
import org.dromara.gis.domain.GisExportLog;
import org.dromara.gis.domain.GisImportLog;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.mapper.GisChangeLogMapper;
import org.dromara.gis.mapper.GisExportLogMapper;
import org.dromara.gis.mapper.GisImportLogMapper;
import org.dromara.gis.service.GisAuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

/**
 * GIS审计日志服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisAuditLogServiceImpl implements GisAuditLogService {

    private static final int REMARK_MAX_LENGTH = 7000;

    private final GisImportLogMapper importLogMapper;
    private final GisExportLogMapper exportLogMapper;
    private final GisChangeLogMapper changeLogMapper;
    private final JsonMapper jsonMapper;

    /**
     * 记录导入日志。
     *
     * @param importType   导入类型
     * @param fileName     文件名称
     * @param totalCount   总条数
     * @param successCount 成功条数
     * @param failCount    失败条数
     * @param resultStatus 结果状态
     * @param remark       备注
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordImport(
        String importType,
        String fileName,
        int totalCount,
        int successCount,
        int failCount,
        String resultStatus,
        String remark
    ) {
        GisImportLog log = new GisImportLog();
        log.setImportType(importType);
        log.setFileName(fileName);
        log.setTotalCount(totalCount);
        log.setSuccessCount(successCount);
        log.setFailCount(failCount);
        log.setImportUserId(currentUserId());
        log.setImportTime(LocalDateTime.now());
        log.setResultStatus(resultStatus);
        log.setRemark(StringUtils.abbreviate(remark, REMARK_MAX_LENGTH));
        importLogMapper.insert(log);
    }

    /**
     * 记录导出日志。
     *
     * @param exportType      导出类型
     * @param exportCondition 导出条件
     * @param exportCount     导出条数
     * @param resultStatus    结果状态
     * @param remark          备注
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordExport(String exportType, Object exportCondition, int exportCount, String resultStatus, String remark) {
        GisExportLog log = new GisExportLog();
        log.setExportType(exportType);
        log.setExportCondition(toJson(exportCondition));
        log.setExportCount(exportCount);
        log.setExportUserId(currentUserId());
        log.setExportTime(LocalDateTime.now());
        log.setResultStatus(resultStatus);
        log.setRemark(remark);
        exportLogMapper.insert(log);
    }

    /**
     * 记录业务变更日志。
     *
     * @param bizType       业务对象类型
     * @param bizId         业务对象ID
     * @param operationType 操作类型
     * @param beforeContent 变更前内容
     * @param afterContent  变更后内容
     * @param remark        备注
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordChange(
        GisChangeBizTypeEnum bizType,
        Long bizId,
        GisChangeOperationTypeEnum operationType,
        Object beforeContent,
        Object afterContent,
        String remark
    ) {
        GisChangeLog log = new GisChangeLog();
        log.setBizType(bizType.getCode());
        log.setBizId(bizId);
        log.setOperationType(operationType.getCode());
        log.setBeforeContent(toJson(beforeContent));
        log.setAfterContent(toJson(afterContent));
        log.setOperationUserId(currentUserId());
        log.setOperationTime(LocalDateTime.now());
        log.setOperationIp(currentIp());
        log.setRemark(remark);
        changeLogMapper.insert(log);
    }

    /**
     * 转换JSON内容。
     *
     * @param content 内容
     * @return JSON字符串
     */
    private String toJson(Object content) {
        return content == null ? null : jsonMapper.writeValueAsString(content);
    }

    /**
     * 获取当前用户ID。
     *
     * @return 用户ID
     */
    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (NotLoginException e) {
            return null;
        }
    }

    /**
     * 获取当前请求IP。
     *
     * @return 请求IP
     */
    private String currentIp() {
        return ServletUtils.getRequest() == null ? null : ServletUtils.getClientIP();
    }
}
