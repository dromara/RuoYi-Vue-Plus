package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceCollectModeEnum;
import org.dromara.gis.enums.GisDeviceCollectResultStatusEnum;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.pull.GisDevicePullExecutor;
import org.dromara.gis.service.IGisDeviceCollectTaskService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * GIS设备采集任务Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceCollectTaskServiceImpl implements IGisDeviceCollectTaskService {

    private final GisDeviceCollectTaskMapper collectTaskMapper;

    /**
     * 主动拉取执行器。
     */
    private final GisDevicePullExecutor pullExecutor;

    /**
     * 监测设备 Mapper：仅用于把列表里的设备ID、接入配置ID换成可读名称。
     *
     * <p>用 {@code selectVoByIds} 而非 {@code selectById}/{@code selectVoList}：
     * 前者没有加部门数据权限，补名称时不会因为权限范围把名字补丢，
     * 出现「任务看得见、设备名却是空的」这种半截数据。</p>
     */
    private final GisMonitorDeviceMapper monitorDeviceMapper;

    /**
     * 设备接入配置 Mapper：用于把接入配置ID换成可读名称。
     */
    private final GisDeviceAccessConfigMapper accessConfigMapper;

    /**
     * 查询设备采集任务。
     *
     * @param taskId 任务ID
     * @return 设备采集任务
     */
    @Override
    public GisDeviceCollectTaskVo queryById(Long taskId) {
        GisDeviceCollectTaskVo vo = collectTaskMapper.selectVoById(taskId);
        enrichDisplayNames(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询设备采集任务。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备采集任务分页列表
     */
    @Override
    public PageResult<GisDeviceCollectTaskVo> queryPageList(GisDeviceCollectTaskBo bo, PageQuery pageQuery) {
        Page<GisDeviceCollectTaskVo> result = collectTaskMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        enrichDisplayNames(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备采集任务列表。
     *
     * @param bo 查询条件
     * @return 设备采集任务列表
     */
    @Override
    public List<GisDeviceCollectTaskVo> queryList(GisDeviceCollectTaskBo bo) {
        List<GisDeviceCollectTaskVo> records = collectTaskMapper.selectVoList(buildQueryWrapper(bo));
        enrichDisplayNames(records);
        return records;
    }

    /**
     * 批量补全设备名称与接入配置名称。
     *
     * <p>列表与详情都只展示名称，不展示裸 ID：任务ID 对运维没有可读性，
     * 「这个任务采的是哪个站点」才是他要在列表里一眼看到的信息。</p>
     *
     * @param records 采集任务响应列表
     */
    private void enrichDisplayNames(List<GisDeviceCollectTaskVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        enrichDeviceNames(records);
        enrichAccessConfigNames(records);
    }

    /**
     * 补全监测设备名称。
     *
     * @param records 采集任务响应列表
     */
    private void enrichDeviceNames(List<GisDeviceCollectTaskVo> records) {
        List<Long> deviceIds = records.stream()
            .map(GisDeviceCollectTaskVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        if (devices == null || devices.isEmpty()) {
            return;
        }
        Map<Long, String> deviceNameMap = devices.stream()
            .filter(device -> device != null && device.getDeviceId() != null)
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, GisMonitorDeviceVo::getDeviceName,
                (left, right) -> left));
        records.forEach(item -> item.setDeviceName(deviceNameMap.get(item.getDeviceId())));
    }

    /**
     * 补全接入配置名称。
     *
     * @param records 采集任务响应列表
     */
    private void enrichAccessConfigNames(List<GisDeviceCollectTaskVo> records) {
        List<Long> accessConfigIds = records.stream()
            .map(GisDeviceCollectTaskVo::getAccessConfigId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (accessConfigIds.isEmpty()) {
            return;
        }
        List<GisDeviceAccessConfigVo> accessConfigs = accessConfigMapper.selectVoByIds(accessConfigIds);
        if (accessConfigs == null || accessConfigs.isEmpty()) {
            return;
        }
        Map<Long, String> accessConfigNameMap = accessConfigs.stream()
            .filter(config -> config != null && config.getConfigId() != null)
            .collect(Collectors.toMap(GisDeviceAccessConfigVo::getConfigId, GisDeviceAccessConfigVo::getConfigName,
                (left, right) -> left));
        records.forEach(item -> item.setAccessConfigName(accessConfigNameMap.get(item.getAccessConfigId())));
    }

    /**
     * 构建设备采集任务查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceCollectTask> buildQueryWrapper(GisDeviceCollectTaskBo bo) {
        return Wrappers.lambdaQuery(GisDeviceCollectTask.class)
            .like(StringUtils.isNotBlank(bo.getTaskName()), GisDeviceCollectTask::getTaskName, bo.getTaskName())
            .eq(StringUtils.isNotBlank(bo.getTaskCode()), GisDeviceCollectTask::getTaskCode, bo.getTaskCode())
            .eq(bo.getDeviceId() != null, GisDeviceCollectTask::getDeviceId, bo.getDeviceId())
            .eq(bo.getAccessConfigId() != null, GisDeviceCollectTask::getAccessConfigId, bo.getAccessConfigId())
            .eq(StringUtils.isNotBlank(bo.getCollectMode()), GisDeviceCollectTask::getCollectMode, bo.getCollectMode())
            .eq(StringUtils.isNotBlank(bo.getEnabled()), GisDeviceCollectTask::getEnabled, bo.getEnabled())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisDeviceCollectTask::getStatus, bo.getStatus())
            .orderByAsc(GisDeviceCollectTask::getTaskId);
    }

    /**
     * 新增设备采集任务。
     *
     * @param bo 设备采集任务
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisDeviceCollectTaskBo bo) {
        GisDeviceCollectTask add = MapstructUtils.convert(bo, GisDeviceCollectTask.class);
        validEntityBeforeSave(add);
        boolean flag = collectTaskMapper.insert(add) > 0;
        if (flag) {
            bo.setTaskId(add.getTaskId());
        }
        return flag;
    }

    /**
     * 修改设备采集任务。
     *
     * @param bo 设备采集任务
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisDeviceCollectTaskBo bo) {
        GisDeviceCollectTask update = MapstructUtils.convert(bo, GisDeviceCollectTask.class);
        validEntityBeforeSave(update);
        return collectTaskMapper.updateById(update) > 0;
    }

    /**
     * 修改设备采集任务状态。
     *
     * <p>只更新状态列：列表开关切换只提交主键与状态，若走全量修改会因任务编号与名称必填校验失败。</p>
     *
     * @param taskId 任务ID
     * @param status 新状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long taskId, String status) {
        GisValidationSupport.validStatus(status);
        GisDeviceCollectTask update = new GisDeviceCollectTask();
        update.setTaskId(taskId);
        update.setStatus(status);
        return collectTaskMapper.updateById(update) > 0;
    }

    /**
     * 删除设备采集任务。
     *
     * @param ids 任务ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return collectTaskMapper.deleteByIds(ids) > 0;
    }

    /**
     * 手动执行一次采集任务。
     *
     * <p>只有主动拉取（{@code PULL}）任务支持手动执行：其余模式的采集由设备侧
     * 或人工录入驱动，没有可调用的执行器。任务不存在时保持原有的异常语义。</p>
     *
     * @param taskId 任务ID
     * @return 是否执行完成
     */
    @Override
    public Boolean runOnce(Long taskId) {
        GisDeviceCollectTask task = collectTaskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("设备采集任务不存在");
        }
        if (!GisDeviceCollectModeEnum.PULL.getCode().equals(task.getCollectMode())) {
            throw new ServiceException("仅主动拉取采集任务支持手动执行");
        }
        pullExecutor.executeTask(taskId);
        return true;
    }

    /**
     * 保存前校验设备采集任务。
     *
     * @param entity 设备采集任务
     */
    private void validEntityBeforeSave(GisDeviceCollectTask entity) {
        if (entity == null) {
            throw new ServiceException("设备采集任务不能为空");
        }
        if (StringUtils.isBlank(entity.getTaskCode())) {
            throw new ServiceException("任务编号不能为空");
        }
        if (StringUtils.isBlank(entity.getTaskName())) {
            throw new ServiceException("任务名称不能为空");
        }
        if (collectTaskMapper.existsByTaskCode(entity.getTaskCode(), entity.getTaskId())) {
            throw new ServiceException("采集任务编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getCollectMode()) && !GisDeviceCollectModeEnum.isValid(entity.getCollectMode())) {
            throw new ServiceException("采集模式不合法");
        }
        if (StringUtils.isNotBlank(entity.getLastResultStatus())
            && !GisDeviceCollectResultStatusEnum.isValid(entity.getLastResultStatus())) {
            throw new ServiceException("采集结果状态不合法");
        }
        GisValidationSupport.validStatus(entity.getEnabled());
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validNonNegative(entity.getCollectInterval(), "采集间隔");
    }
}
