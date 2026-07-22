package org.dromara.gis.service;

import org.dromara.gis.enums.GisChangeOperationTypeEnum;
import org.dromara.gis.enums.GisChangeBizTypeEnum;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * GIS审计日志服务。
 *
 * @author Liu Hao
 */
public interface GisAuditLogService {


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
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    void recordImport(
        String importType,
        String fileName,
        int totalCount,
        int successCount,
        int failCount,
        String resultStatus,
        String remark
    );
    /**
     * 记录导出日志。
     *
     * @param exportType      导出类型
     * @param exportCondition 导出条件
     * @param exportCount     导出条数
     * @param resultStatus    结果状态
     * @param remark          备注
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    void recordExport(String exportType, Object exportCondition, int exportCount, String resultStatus, String remark);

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
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordChange(
        GisChangeBizTypeEnum bizType,
        Long bizId,
        GisChangeOperationTypeEnum operationType,
        Object beforeContent,
        Object afterContent,
        String remark
    );
}
