package org.dromara.gis.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.service.query.GisDeviceControlActionScope;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * GIS设备控制动作配置解析器。
 *
 * @author Liu Hao
 */
@Service
public class GisDeviceControlActionResolver {

    private final GisDeviceControlActionMapper actionMapper;

    /**
     * 创建动作解析器。
     *
     * @param actionMapper 动作配置Mapper
     */
    public GisDeviceControlActionResolver(GisDeviceControlActionMapper actionMapper) {
        this.actionMapper = actionMapper;
    }

    /**
     * 按设备作用域解析启用动作。
     *
     * @param device 监测设备
     * @param actionCode 设备动作编码
     * @return 最匹配的动作配置
     */
    public GisDeviceControlActionVo resolve(GisMonitorDeviceVo device, String actionCode) {
        if (device == null || device.getDeviceId() == null) {
            throw new ServiceException("设备不存在");
        }
        if (StringUtils.isBlank(actionCode)) {
            throw new ServiceException("控制动作编码不能为空");
        }
        GisDeviceControlActionScope scope = new GisDeviceControlActionScope(device.getDeviceId(),
            device.getAccessConfigId(), device.getDeviceType(), device.getDeviceBrand(), device.getDeviceModel());
        List<GisDeviceControlActionVo> candidates = actionMapper.selectEnabledCandidates(actionCode, scope);
        return candidates.stream()
            .filter(candidate -> matches(candidate, scope))
            .max(Comparator.comparingInt((GisDeviceControlActionVo candidate) -> specificity(candidate, scope))
                .thenComparing(GisDeviceControlActionVo::getPriority, Comparator.nullsFirst(Integer::compareTo))
                .thenComparing(GisDeviceControlActionVo::getActionConfigId, Comparator.nullsLast(Long::compareTo)))
            .orElseThrow(() -> new ServiceException("控制动作未配置: " + actionCode));
    }

    private boolean matches(GisDeviceControlActionVo candidate, GisDeviceControlActionScope scope) {
        return (candidate.getDeviceId() == null || candidate.getDeviceId().equals(scope.deviceId()))
            && (candidate.getAccessConfigId() == null || candidate.getAccessConfigId().equals(scope.accessConfigId()))
            && matchesText(candidate.getDeviceType(), scope.deviceType())
            && matchesText(candidate.getDeviceBrand(), scope.deviceBrand())
            && matchesText(candidate.getDeviceModel(), scope.deviceModel());
    }

    private boolean matchesText(String configured, String actual) {
        return StringUtils.isBlank(configured) || configured.equalsIgnoreCase(actual);
    }

    private int specificity(GisDeviceControlActionVo candidate, GisDeviceControlActionScope scope) {
        int score = 0;
        if (candidate.getDeviceId() != null && candidate.getDeviceId().equals(scope.deviceId())) score += 1000;
        if (candidate.getAccessConfigId() != null && candidate.getAccessConfigId().equals(scope.accessConfigId())) score += 100;
        if (StringUtils.isNotBlank(candidate.getDeviceBrand()) && candidate.getDeviceBrand().equalsIgnoreCase(scope.deviceBrand())) score += 10;
        if (StringUtils.isNotBlank(candidate.getDeviceModel()) && candidate.getDeviceModel().equalsIgnoreCase(scope.deviceModel())) score += 10;
        if (StringUtils.isNotBlank(candidate.getDeviceType()) && candidate.getDeviceType().equalsIgnoreCase(scope.deviceType())) score += 1;
        return score;
    }
}
