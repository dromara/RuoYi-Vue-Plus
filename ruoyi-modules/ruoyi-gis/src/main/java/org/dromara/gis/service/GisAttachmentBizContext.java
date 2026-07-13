package org.dromara.gis.service;

/**
 * GIS附件关联业务对象上下文。
 *
 * @param bizType   关联业务类型
 * @param bizId     关联业务标识
 * @param bizName   关联业务名称
 * @param longitude 经度
 * @param latitude  纬度
 * @author Liu Hao
 */
public record GisAttachmentBizContext(
    String bizType,
    String bizId,
    String bizName,
    Double longitude,
    Double latitude
) {
}
