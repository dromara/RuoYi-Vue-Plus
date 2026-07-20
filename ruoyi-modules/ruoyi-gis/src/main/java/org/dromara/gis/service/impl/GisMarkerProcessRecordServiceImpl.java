package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisMarkerProcessRecord;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.enums.GisMarkerProcessStatusEnum;
import org.dromara.gis.mapper.GisMarkerProcessRecordMapper;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
import org.dromara.gis.service.IGisMarkerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS标注处理记录Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisMarkerProcessRecordServiceImpl implements IGisMarkerProcessRecordService {

    private final GisMarkerProcessRecordMapper recordMapper;

    private final IGisMarkerService markerService;

    /**
     * 查询标注点处理记录列表。
     *
     * @param markerId 标注点ID
     * @return 标注点处理记录列表
     */
    @Override
    public List<GisMarkerProcessRecordVo> queryListByMarkerId(Long markerId) {
        ensureMarkerExists(markerId);
        return recordMapper.selectVoList(buildQueryWrapper(markerId));
    }

    /**
     * 构建标注处理记录查询条件。
     *
     * @param markerId 标注点ID
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMarkerProcessRecord> buildQueryWrapper(Long markerId) {
        return Wrappers.lambdaQuery(GisMarkerProcessRecord.class)
            .eq(GisMarkerProcessRecord::getMarkerId, markerId)
            .orderByDesc(GisMarkerProcessRecord::getProcessTime)
            .orderByDesc(GisMarkerProcessRecord::getRecordId);
    }

    /**
     * 新增标注处理记录。
     *
     * @param bo 标注处理记录
     * @return 是否新增成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisMarkerProcessRecordBo bo) {
        validBoBeforeSave(bo);
        GisMarkerVo marker = ensureMarkerExists(bo.getMarkerId());
        GisMarkerProcessRecord add = MapstructUtils.convert(bo, GisMarkerProcessRecord.class);
        fillDefaultsBeforeInsert(add);
        add.setBeforeStatus(marker.getProcessStatus());
        boolean saved = recordMapper.insert(add) > 0;
        if (!saved) {
            throw new ServiceException("处理记录保存失败");
        }
        Boolean updated = markerService.updateStatusDirect(add.getMarkerId(), add.getAfterStatus());
        if (!Boolean.TRUE.equals(updated)) {
            throw new ServiceException("标注处理状态更新失败");
        }
        return true;
    }

    /**
     * 新增标注状态变更处理记录。
     *
     * @param markerId    标注点ID
     * @param afterStatus 处理后状态
     * @return 是否新增成功
     */
    @Override
    public Boolean insertStatusChangeRecord(Long markerId, String afterStatus) {
        GisMarkerProcessRecordBo bo = new GisMarkerProcessRecordBo();
        bo.setMarkerId(markerId);
        bo.setAfterStatus(afterStatus);
        bo.setProcessContent("更新标注处理状态");
        bo.setProcessResult("状态更新为" + GisMarkerProcessStatusEnum.getInfoByCode(afterStatus));
        return insertByBo(bo);
    }

    /**
     * 保存前校验标注处理记录。
     *
     * @param bo 标注处理记录
     */
    private void validBoBeforeSave(GisMarkerProcessRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("处理记录不能为空");
        }
        if (bo.getMarkerId() == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        if (StringUtils.isBlank(bo.getProcessContent())) {
            throw new ServiceException("处理内容不能为空");
        }
        if (StringUtils.isBlank(bo.getAfterStatus()) || !GisMarkerProcessStatusEnum.isValid(bo.getAfterStatus())) {
            throw new ServiceException("处理后状态不正确");
        }
    }

    /**
     * 校验标注点存在。
     *
     * @param markerId 标注点ID
     * @return 标注点详情
     */
    private GisMarkerVo ensureMarkerExists(Long markerId) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        GisMarkerVo marker = markerService.queryById(markerId);
        if (marker == null) {
            throw new ServiceException("标注点不存在或无权访问");
        }
        return marker;
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity 标注处理记录
     */
    private void fillDefaultsBeforeInsert(GisMarkerProcessRecord entity) {
        if (entity.getProcessUserId() == null) {
            entity.setProcessUserId(currentUserId());
        }
        if (entity.getProcessTime() == null) {
            entity.setProcessTime(LocalDateTime.now());
        }
    }

    /**
     * 获取当前用户ID，测试或无登录上下文时降级为0。
     *
     * @return 当前用户ID
     */
    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        return userId == null ? 0L : userId;
    }
}
