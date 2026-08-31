package org.dromara.gis;

import io.github.linpeilie.BaseCycleAvoidingMapper;
import io.github.linpeilie.BaseMapMapper;
import io.github.linpeilie.BaseMapper;
import io.github.linpeilie.ConverterFactory;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.GisAttachmentToGisAttachmentVoMapperImpl;
import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisDeviceRawDataToGisDeviceRawDataVoMapperImpl;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMarkerProcessRecord;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataHistoryToGisMonitorDataHistoryVoMapperImpl;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDataLatestToGisMonitorDataLatestVoMapperImpl;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisMqttTopicRule;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisOperationRecord;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisAttachmentBo;
import org.dromara.gis.domain.bo.GisAttachmentBoToGisAttachmentMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBoToGisDeviceAccessConfigMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.bo.GisDeviceControlActionBoToGisDeviceControlActionMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.bo.GisDeviceBindBoToGisDeviceBindMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBoToGisDeviceCollectTaskMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBoToGisDeviceMetricConfigMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.bo.GisDeviceRawDataBoToGisDeviceRawDataMapperImpl;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBoToGisHydraulicFacilityMapperImpl;
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.bo.GisLayerBoToGisLayerMapperImpl;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMarkerBoToGisMarkerMapperImpl;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBoToGisMarkerProcessRecordMapperImpl;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBoToGisMonitorDataHistoryMapperImpl;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBoToGisMonitorDataLatestMapperImpl;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBoToGisMonitorDeviceMapperImpl;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBoToGisMqttTopicRuleMapperImpl;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisOutfallBoToGisOutfallMapperImpl;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineBoToGisPipelineMapperImpl;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBoToGisPipelineNodeMapperImpl;
import org.dromara.gis.domain.bo.GisOperationRecordBo;
import org.dromara.gis.domain.bo.GisOperationRecordBoToGisOperationRecordMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;

import java.util.HashMap;
import java.util.Map;

/**
 * GIS服务单元测试转换器工厂。
 *
 * @author Liu Hao
 */
public class GisTestConverterFactory implements ConverterFactory {

    private final Map<String, BaseMapper<?, ?>> mapperMap = new HashMap<>();

    /**
     * 创建测试转换器工厂。
     */
    public GisTestConverterFactory() {
        register(GisEnterpriseBo.class, GisEnterprise.class, new GisEnterpriseBoToGisEnterpriseMapperImpl());
        register(GisOutfallBo.class, GisOutfall.class, new GisOutfallBoToGisOutfallMapperImpl());
        register(GisEmergencyPoolBo.class, GisEmergencyPool.class, new GisEmergencyPoolBoToGisEmergencyPoolMapperImpl());
        register(GisHydraulicFacilityBo.class, GisHydraulicFacility.class, new GisHydraulicFacilityBoToGisHydraulicFacilityMapperImpl());
        register(GisLayerBo.class, GisLayer.class, new GisLayerBoToGisLayerMapperImpl());
        register(GisPipelineBo.class, GisPipeline.class, new GisPipelineBoToGisPipelineMapperImpl());
        register(GisPipelineNodeBo.class, GisPipelineNode.class, new GisPipelineNodeBoToGisPipelineNodeMapperImpl());
        register(GisOperationRecordBo.class, GisOperationRecord.class, new GisOperationRecordBoToGisOperationRecordMapperImpl());
        register(GisMonitorDeviceBo.class, GisMonitorDevice.class, new GisMonitorDeviceBoToGisMonitorDeviceMapperImpl());
        register(GisDeviceBindBo.class, GisDeviceBind.class, new GisDeviceBindBoToGisDeviceBindMapperImpl());
        register(GisDeviceAccessConfigBo.class, GisDeviceAccessConfig.class, new GisDeviceAccessConfigBoToGisDeviceAccessConfigMapperImpl());
        register(GisDeviceControlActionBo.class, GisDeviceControlAction.class, new GisDeviceControlActionBoToGisDeviceControlActionMapperImpl());
        register(GisMqttTopicRuleBo.class, GisMqttTopicRule.class, new GisMqttTopicRuleBoToGisMqttTopicRuleMapperImpl());
        register(GisDeviceMetricConfigBo.class, GisDeviceMetricConfig.class, new GisDeviceMetricConfigBoToGisDeviceMetricConfigMapperImpl());
        register(GisDeviceCollectTaskBo.class, GisDeviceCollectTask.class, new GisDeviceCollectTaskBoToGisDeviceCollectTaskMapperImpl());
        register(GisDeviceRawDataBo.class, GisDeviceRawData.class, new GisDeviceRawDataBoToGisDeviceRawDataMapperImpl());
        register(GisMonitorDataHistoryBo.class, GisMonitorDataHistory.class, new GisMonitorDataHistoryBoToGisMonitorDataHistoryMapperImpl());
        register(GisMonitorDataLatestBo.class, GisMonitorDataLatest.class, new GisMonitorDataLatestBoToGisMonitorDataLatestMapperImpl());
        register(GisDeviceRawData.class, GisDeviceRawDataVo.class, new GisDeviceRawDataToGisDeviceRawDataVoMapperImpl());
        register(GisMonitorDataHistory.class, GisMonitorDataHistoryVo.class, new GisMonitorDataHistoryToGisMonitorDataHistoryVoMapperImpl());
        register(GisMonitorDataLatest.class, GisMonitorDataLatestVo.class, new GisMonitorDataLatestToGisMonitorDataLatestVoMapperImpl());
        register(GisMarkerBo.class, GisMarker.class, new GisMarkerBoToGisMarkerMapperImpl());
        register(GisAttachmentBo.class, GisAttachment.class, new GisAttachmentBoToGisAttachmentMapperImpl());
        register(GisAttachment.class, GisAttachmentVo.class, new GisAttachmentToGisAttachmentVoMapperImpl());
        register(GisMarkerProcessRecordBo.class, GisMarkerProcessRecord.class, new GisMarkerProcessRecordBoToGisMarkerProcessRecordMapperImpl());
        register(GisTopologyEdgeBo.class, GisTopologyEdge.class, new GisTopologyEdgeBoToGisTopologyEdgeMapperImpl());
    }

    /**
     * 获取普通转换器。
     *
     * @param sourceClass 源类型
     * @param targetClass 目标类型
     * @return 普通转换器
     */
    @SuppressWarnings("unchecked")
    @Override
    public <S, T> BaseMapper<S, T> getMapper(Class<S> sourceClass, Class<T> targetClass) {
        return (BaseMapper<S, T>) mapperMap.get(key(sourceClass, targetClass));
    }

    /**
     * 获取循环引用转换器。
     *
     * @param sourceClass 源类型
     * @param targetClass 目标类型
     * @return 循环引用转换器
     */
    @Override
    public <S, T> BaseCycleAvoidingMapper<S, T> getCycleAvoidingMapper(Class<S> sourceClass, Class<T> targetClass) {
        return null;
    }

    /**
     * 获取Map转换器。
     *
     * @param sourceClass 源类型
     * @return Map转换器
     */
    @Override
    public <S> BaseMapMapper<S> getMapMapper(Class<S> sourceClass) {
        return null;
    }

    /**
     * 注册转换器。
     *
     * @param sourceClass 源类型
     * @param targetClass 目标类型
     * @param mapper      转换器
     * @param <S>         源类型
     * @param <T>         目标类型
     */
    private <S, T> void register(Class<S> sourceClass, Class<T> targetClass, BaseMapper<S, T> mapper) {
        mapperMap.put(key(sourceClass, targetClass), mapper);
    }

    /**
     * 构造转换器键。
     *
     * @param sourceClass 源类型
     * @param targetClass 目标类型
     * @return 转换器键
     */
    private String key(Class<?> sourceClass, Class<?> targetClass) {
        return sourceClass.getName() + "->" + targetClass.getName();
    }
}
