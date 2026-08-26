package org.dromara.gis.control.reply;

/**
 * GIS控制回执规则判定结果。
 *
 * @param success 是否判定成功，null表示规则无法明确判定
 * @param responseCode 业务响应码
 * @param reason 原因说明
 * @author Liu Hao
 */
public record GisControlReplyDecision(Boolean success, String responseCode, String reason) {
}
