package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaIgnore;
import org.dromara.gis.controller.GisDeviceAccessConfigController;
import org.dromara.gis.controller.GisDeviceCollectTaskController;
import org.dromara.gis.controller.GisDeviceMetricConfigController;
import org.dromara.gis.controller.GisDeviceRawDataController;
import org.dromara.gis.controller.GisDeviceStatusController;
import org.dromara.gis.controller.GisMonitorDataController;
import org.dromara.gis.controller.GisMonitorDeviceController;
import org.dromara.gis.controller.GisControlCommandController;
import org.dromara.gis.controller.GisDeviceControlActionController;
import org.dromara.gis.controller.GisMqttTopicRuleController;
import org.dromara.gis.controller.GisDashboardController;
import org.dromara.gis.controller.GisHydraulicFacilityController;
import org.dromara.gis.controller.GisHttpDeviceDataUploadController;
import org.dromara.gis.controller.GisVideoChannelController;
import org.dromara.gis.controller.GisWarningRecordController;
import org.dromara.gis.controller.GisWarningRuleController;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.bo.GisDeviceStatusLogBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceLatestQueryBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.bo.GisVideoChannelBo;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.bo.GisWarningRuleBo;
import org.dromara.gis.service.IGisHttpDeviceUploadService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3ControllerPolicyTest {

    /**
     * 配置类控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void configurationControllersExposeExpectedRoutesAndPermissions() throws Exception {
        assertController(GisDeviceAccessConfigController.class, GisDeviceAccessConfigBo.class,
            "/gis/device-access-config", "gis:deviceAccessConfig:list");
        assertController(GisDeviceMetricConfigController.class, GisDeviceMetricConfigBo.class,
            "/gis/device-metric-config", "gis:deviceMetricConfig:list");
        assertController(GisDeviceCollectTaskController.class, GisDeviceCollectTaskBo.class,
            "/gis/device-collect-task", "gis:deviceCollectTask:list");
        assertController(GisDeviceRawDataController.class, GisDeviceRawDataBo.class,
            "/gis/device-raw-data", "gis:deviceRawData:list");
        assertController(GisDeviceControlActionController.class, GisDeviceControlActionBo.class,
            "/gis/device-control-action", "gis:deviceControlAction:list");
        assertController(GisMqttTopicRuleController.class, GisMqttTopicRuleBo.class,
            "/gis/mqtt-topic-rule", "gis:mqttTopicRule:list");

        Method actionStatus = GisDeviceControlActionController.class.getDeclaredMethod("changeStatus", GisDeviceControlActionBo.class);
        assertThat(actionStatus.getAnnotation(PutMapping.class).value()).containsExactly("/status");
        assertThat(actionStatus.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceControlAction:edit");

        Method topicStatus = GisMqttTopicRuleController.class.getDeclaredMethod("changeStatus", GisMqttTopicRuleBo.class);
        assertThat(topicStatus.getAnnotation(PutMapping.class).value()).containsExactly("/status");
        assertThat(topicStatus.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:mqttTopicRule:edit");

        Method rawInfo = GisDeviceRawDataController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(rawInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceRawData:query");

        Method removeByDevice = GisDeviceRawDataController.class.getDeclaredMethod("removeByDevice", Long.class);
        assertThat(removeByDevice.getAnnotation(DeleteMapping.class).value()).containsExactly("/device/{deviceId}");
        assertThat(removeByDevice.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceRawData:remove");

        Method removeByAccessConfig = GisDeviceRawDataController.class.getDeclaredMethod("removeByAccessConfig", Long.class);
        assertThat(removeByAccessConfig.getAnnotation(DeleteMapping.class).value()).containsExactly("/access-config/{configId}");
        assertThat(removeByAccessConfig.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceRawData:remove");

        Method test = GisDeviceAccessConfigController.class.getDeclaredMethod("test", Long.class);
        assertThat(test.getAnnotation(PostMapping.class).value()).containsExactly("/{configId}/test");
        assertThat(test.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceAccessConfig:test");

        Method run = GisDeviceCollectTaskController.class.getDeclaredMethod("run", Long.class);
        assertThat(run.getAnnotation(PostMapping.class).value()).containsExactly("/{taskId}/run");
        assertThat(run.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceCollectTask:run");
    }

    /**
     * 监测数据控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void monitorDataControllerExposesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisMonitorDataController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/gis/monitor-data");

        Method latest = GisMonitorDataController.class.getDeclaredMethod("latest", GisMonitorDataLatestBo.class, PageQuery.class);
        assertThat(latest.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:latest");

        Method history = GisMonitorDataController.class.getDeclaredMethod("history", GisMonitorDataHistoryBo.class, PageQuery.class);
        assertThat(history.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:history");

        Method manual = GisMonitorDataController.class.getDeclaredMethod("manual", GisMonitorDataWriteBo.class);
        assertThat(manual.getAnnotation(PostMapping.class).value()).containsExactly("/manual");
        assertThat(manual.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:write");

        Method simulate = GisMonitorDataController.class.getDeclaredMethod("simulate", GisMonitorDataWriteBo.class);
        assertThat(simulate.getAnnotation(PostMapping.class).value()).containsExactly("/simulate");
        assertThat(simulate.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:simulate");

        Method deviceLatest = GisMonitorDataController.class.getDeclaredMethod("deviceLatest", Long.class, String.class, String.class);
        assertThat(deviceLatest.getAnnotation(GetMapping.class).value()).containsExactly("/device/{deviceId}/latest");
        assertThat(deviceLatest.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:latest");

        Method devicesLatest = GisMonitorDataController.class.getDeclaredMethod("devicesLatest", GisMonitorDeviceLatestQueryBo.class);
        assertThat(devicesLatest.getAnnotation(GetMapping.class).value()).containsExactly("/devices/latest");
        assertThat(devicesLatest.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:latest");

        Method deviceHistory = GisMonitorDataController.class.getDeclaredMethod(
            "deviceHistory", Long.class, String.class, String.class, LocalDateTime.class, LocalDateTime.class, PageQuery.class);
        assertThat(deviceHistory.getAnnotation(GetMapping.class).value()).containsExactly("/device/{deviceId}/history");
        assertThat(deviceHistory.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:history");
    }

    /**
     * 监测设备控制器暴露监控分页路由。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void monitorDeviceControllerExposesMonitorListRoute() throws Exception {
        assertThat(GisMonitorDeviceController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/gis/monitor-device");

        Method monitorList = GisMonitorDeviceController.class.getDeclaredMethod("monitorList", GisMonitorDeviceBo.class, PageQuery.class);
        assertThat(monitorList.getAnnotation(GetMapping.class).value()).containsExactly("/monitor/list");
        assertThat(monitorList.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorDevice:list");
    }

    /**
     * 水利设施控制器暴露聚合详情路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void hydraulicFacilityControllerExposesDetailRoute() throws Exception {
        assertThat(GisHydraulicFacilityController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/hydraulicFacility");
        Method detail = GisHydraulicFacilityController.class.getDeclaredMethod("detail", Long.class);
        assertThat(detail.getAnnotation(GetMapping.class).value()).containsExactly("/{facilityId}/detail");
        assertThat(detail.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:hydraulicFacility:query");
    }

    /**
     * HTTP设备上传控制器暴露固定免登录路由。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void httpDeviceUploadControllerExposesFixedPublicRoute() throws Exception {
        assertThat(GisHttpDeviceDataUploadController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/data");

        Method upload = GisHttpDeviceDataUploadController.class.getDeclaredMethod("upload", String.class);
        assertThat(upload.getAnnotation(PostMapping.class).value()).containsExactly("/upload");
        assertThat(upload.getAnnotation(SaIgnore.class)).isNotNull();
        assertThat(upload.getReturnType()).isEqualTo(Map.class);
        assertThat(GisHttpDeviceDataUploadController.class.getDeclaredFields())
            .extracting(Field::getType)
            .contains(IGisHttpDeviceUploadService.class);
    }

    /**
     * 设备状态控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void deviceStatusControllerExposesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisDeviceStatusController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/gis/device-status");

        Method list = GisDeviceStatusController.class.getDeclaredMethod("list", GisDeviceStatusLogBo.class, PageQuery.class);
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceStatus:query");

        Method refresh = GisDeviceStatusController.class.getDeclaredMethod("refresh", Long.class);
        assertThat(refresh.getAnnotation(PostMapping.class).value()).containsExactly("/{deviceId}/refresh");
        assertThat(refresh.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceStatus:refresh");

        Method manual = GisDeviceStatusController.class.getDeclaredMethod("manual", Long.class, GisDeviceStatusLogBo.class);
        assertThat(manual.getAnnotation(PutMapping.class).value()).containsExactly("/{deviceId}/manual");
        assertThat(manual.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:deviceStatus:manual");
    }

    /**
     * 预警控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void warningControllersExposeExpectedRoutesAndPermissions() throws Exception {
        assertController(GisWarningRuleController.class, GisWarningRuleBo.class,
            "/gis/warning-rule", "gis:warningRule:list");
        assertController(GisWarningRecordController.class, GisWarningRecordBo.class,
            "/gis/warning-record", "gis:warningRecord:list");

        Method accept = GisWarningRecordController.class.getDeclaredMethod("accept", Long.class);
        assertThat(accept.getAnnotation(PostMapping.class).value()).containsExactly("/{warningId}/accept");
        assertThat(accept.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:warningRecord:process");

        Method process = GisWarningRecordController.class.getDeclaredMethod("process", Long.class, GisWarningRecordBo.class);
        assertThat(process.getAnnotation(PostMapping.class).value()).containsExactly("/{warningId}/process");
        assertThat(process.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:warningRecord:process");

        Method close = GisWarningRecordController.class.getDeclaredMethod("close", Long.class, GisWarningRecordBo.class);
        assertThat(close.getAnnotation(PostMapping.class).value()).containsExactly("/{warningId}/close");
        assertThat(close.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:warningRecord:process");

        Method falsePositive = GisWarningRecordController.class.getDeclaredMethod("falsePositive", Long.class, GisWarningRecordBo.class);
        assertThat(falsePositive.getAnnotation(PostMapping.class).value()).containsExactly("/{warningId}/false-positive");
        assertThat(falsePositive.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:warningRecord:process");
    }

    /**
     * 视频通道和控制指令控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void videoControlControllersExposeExpectedRoutesAndPermissions() throws Exception {
        assertController(GisVideoChannelController.class, GisVideoChannelBo.class,
            "/gis/video-channel", "gis:videoChannel:list");
        assertController(GisControlCommandController.class, GisControlCommandBo.class,
            "/gis/control-command", "gis:controlCommand:list");

        Method playUrl = GisVideoChannelController.class.getDeclaredMethod("playUrl", Long.class);
        assertThat(playUrl.getAnnotation(GetMapping.class).value()).containsExactly("/{channelId}/play-url");

        Method ptz = GisVideoChannelController.class.getDeclaredMethod("ptz", Long.class, String.class);
        assertThat(ptz.getAnnotation(PostMapping.class).value()).containsExactly("/{channelId}/ptz");

        Method precheck = GisControlCommandController.class.getDeclaredMethod("precheck", GisControlCommandBo.class);
        assertThat(precheck.getAnnotation(PostMapping.class).value()).containsExactly("/precheck");

        Method send = GisControlCommandController.class.getDeclaredMethod("send", GisControlCommandBo.class);
        assertThat(send.getAnnotation(PostMapping.class).value()).containsExactly("/send");

        Method progress = GisControlCommandController.class.getDeclaredMethod("progress", Long.class);
        assertThat(progress.getAnnotation(GetMapping.class).value()).containsExactly("/{commandId}/progress");
        assertThat(progress.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:controlCommand:query");

        Method cancel = GisControlCommandController.class.getDeclaredMethod("cancel", Long.class);
        assertThat(cancel.getAnnotation(PostMapping.class).value()).containsExactly("/{commandId}/cancel");
    }

    /**
     * 监测看板控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void dashboardControllerExposesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisDashboardController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/gis/dashboard");

        assertDashboardRoute("summary", "/summary");
        assertDashboardRoute("warningLevel", "/warning-level");
        assertDashboardRoute("warningTrend", "/warning-trend");
        assertDashboardRoute("deviceStatus", "/device-status");
        assertDashboardRoute("drainageRank", "/drainage-rank");
        assertDashboardRoute("realtimeEvents", "/realtime-events");
        assertDashboardRoute("mapStatus", "/map-status");
    }

    /**
     * 校验控制器基础路由和列表权限。
     *
     * @param controllerClass 控制器类型
     * @param boClass BO类型
     * @param path 控制器路径
     * @param listPermission 列表权限
     * @throws Exception 反射失败时抛出
     */
    private void assertController(Class<?> controllerClass, Class<?> boClass, String path, String listPermission) throws Exception {
        assertThat(controllerClass.getAnnotation(RequestMapping.class).value()).containsExactly(path);
        Method list = controllerClass.getDeclaredMethod(
            "list",
            boClass,
            PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly(listPermission);
    }

    /**
     * 校验看板路由和权限。
     *
     * @param methodName 方法名
     * @param path 路由
     * @throws Exception 反射失败时抛出
     */
    private void assertDashboardRoute(String methodName, String path) throws Exception {
        Method method = GisDashboardController.class.getDeclaredMethod(methodName, GisDashboardQueryBo.class);
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly(path);
        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:dashboard:query");
    }
}
