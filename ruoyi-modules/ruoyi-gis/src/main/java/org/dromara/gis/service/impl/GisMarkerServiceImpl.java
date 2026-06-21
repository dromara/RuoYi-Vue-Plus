package org.dromara.gis.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMarkerProcessStatusEnum;
import org.dromara.gis.enums.GisMarkerTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibilityScopeEnum;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.service.IGisMarkerProcessRecordService;
import org.dromara.gis.service.IGisMarkerService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;

/**
 * GIS用户标注点Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
public class GisMarkerServiceImpl implements IGisMarkerService {

    private static final DateTimeFormatter MARKER_CODE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GisMarkerMapper markerMapper;

    private final IGisMarkerProcessRecordService processRecordService;

    /**
     * 创建GIS用户标注点服务。
     *
     * @param markerMapper         标注点Mapper
     * @param processRecordService 标注处理记录服务
     */
    public GisMarkerServiceImpl(GisMarkerMapper markerMapper,
                                @Lazy IGisMarkerProcessRecordService processRecordService) {
        this.markerMapper = markerMapper;
        this.processRecordService = processRecordService;
    }

    /**
     * 查询GIS用户标注点。
     *
     * @param markerId 标注点ID
     * @return GIS用户标注点
     */
    @Override
    public GisMarkerVo queryById(Long markerId) {
        return markerMapper.selectVoById(markerId);
    }

    /**
     * 分页查询GIS用户标注点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS用户标注点分页列表
     */
    @Override
    public PageResult<GisMarkerVo> queryPageList(GisMarkerBo bo, PageQuery pageQuery) {
        Page<GisMarkerVo> result = markerMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询GIS用户标注点列表。
     *
     * @param bo 查询条件
     * @return GIS用户标注点列表
     */
    @Override
    public List<GisMarkerVo> queryList(GisMarkerBo bo) {
        return markerMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建GIS用户标注点查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMarker> buildQueryWrapper(GisMarkerBo bo) {
        GisMarkerBo query = bo == null ? new GisMarkerBo() : bo;
        return Wrappers.lambdaQuery(GisMarker.class)
            .eq(StringUtils.isNotBlank(query.getMarkerCode()), GisMarker::getMarkerCode, query.getMarkerCode())
            .like(StringUtils.isNotBlank(query.getMarkerName()), GisMarker::getMarkerName, query.getMarkerName())
            .eq(StringUtils.isNotBlank(query.getMarkerType()), GisMarker::getMarkerType, query.getMarkerType())
            .eq(StringUtils.isNotBlank(query.getProcessStatus()), GisMarker::getProcessStatus, query.getProcessStatus())
            .eq(StringUtils.isNotBlank(query.getVisibilityScope()), GisMarker::getVisibilityScope, query.getVisibilityScope())
            .eq(query.getEnterpriseId() != null, GisMarker::getEnterpriseId, query.getEnterpriseId())
            .eq(query.getCreateUserId() != null, GisMarker::getCreateUserId, query.getCreateUserId())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisMarker::getStatus, query.getStatus())
            .orderByDesc(GisMarker::getMarkerTime)
            .orderByDesc(GisMarker::getMarkerId);
    }

    /**
     * 新增GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisMarkerBo bo) {
        GisMarker add = MapstructUtils.convert(bo, GisMarker.class);
        fillDefaultsBeforeInsert(add);
        validEntityBeforeSave(add);
        boolean result = markerMapper.insert(add) > 0;
        if (result && bo != null) {
            bo.setMarkerId(add.getMarkerId());
        }
        return result;
    }

    /**
     * 修改GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisMarkerBo bo) {
        GisMarker update = MapstructUtils.convert(bo, GisMarker.class);
        if (update != null) {
            update.setProcessStatus(null);
        }
        validEntityBeforeSave(update);
        return markerMapper.updateById(update) > 0;
    }

    /**
     * 修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long markerId, String processStatus) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        validProcessStatus(processStatus);
        return processRecordService.insertStatusChangeRecord(markerId, processStatus);
    }

    /**
     * 直接修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatusDirect(Long markerId, String processStatus) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        validProcessStatus(processStatus);
        GisMarker update = new GisMarker();
        update.setMarkerId(markerId);
        update.setProcessStatus(processStatus);
        return markerMapper.updateById(update) > 0;
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity GIS用户标注点
     */
    private void fillDefaultsBeforeInsert(GisMarker entity) {
        if (entity == null) {
            return;
        }
        if (StringUtils.isBlank(entity.getMarkerCode())) {
            entity.setMarkerCode(generateMarkerCode());
        }
        if (StringUtils.isBlank(entity.getProcessStatus())) {
            entity.setProcessStatus(GisMarkerProcessStatusEnum.PENDING.getCode());
        }
        if (entity.getMarkerTime() == null) {
            entity.setMarkerTime(LocalDateTime.now());
        }
        if (entity.getCreateUserId() == null) {
            entity.setCreateUserId(0L);
        }
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        }
    }

    /**
     * 保存前校验GIS用户标注点。
     *
     * @param entity GIS用户标注点
     */
    private void validEntityBeforeSave(GisMarker entity) {
        if (entity == null) {
            throw new ServiceException("标注点不能为空");
        }
        if (StringUtils.isBlank(entity.getMarkerName())) {
            throw new ServiceException("标注名称不能为空");
        }
        validMarkerType(entity.getMarkerType());
        validVisibilityScope(entity.getVisibilityScope());
        if (StringUtils.isNotBlank(entity.getProcessStatus())) {
            validProcessStatus(entity.getProcessStatus());
        }
        validMarkerCoordinate(entity.getLongitude(), entity.getLatitude());
        if (StringUtils.isNotBlank(entity.getMarkerCode()) && markerMapper.existsByMarkerCode(entity.getMarkerCode(), entity.getMarkerId())) {
            throw new ServiceException("标注编号已存在");
        }
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 校验标注类型。
     *
     * @param markerType 标注类型
     */
    private void validMarkerType(String markerType) {
        if (StringUtils.isBlank(markerType) || !GisMarkerTypeEnum.isValid(markerType)) {
            throw new ServiceException("标注类型不正确");
        }
    }

    /**
     * 校验处理状态。
     *
     * @param processStatus 处理状态
     */
    private void validProcessStatus(String processStatus) {
        if (StringUtils.isBlank(processStatus) || !GisMarkerProcessStatusEnum.isValid(processStatus)) {
            throw new ServiceException("处理状态不正确");
        }
    }

    /**
     * 校验可见范围。
     *
     * @param visibilityScope 可见范围
     */
    private void validVisibilityScope(String visibilityScope) {
        if (StringUtils.isBlank(visibilityScope) || !GisMarkerVisibilityScopeEnum.isValid(visibilityScope)) {
            throw new ServiceException("可见范围不正确");
        }
    }

    /**
     * 校验标注点坐标。
     *
     * @param longitude 经度
     * @param latitude  纬度
     */
    private void validMarkerCoordinate(Double longitude, Double latitude) {
        if (longitude == null || latitude == null || longitude < -180D || longitude > 180D || latitude < -90D || latitude > 90D) {
            throw new ServiceException("标注坐标不正确");
        }
    }

    /**
     * 生成标注编号。
     *
     * @return 标注编号
     */
    private String generateMarkerCode() {
        return "MK" + MARKER_CODE_TIME_FORMATTER.format(LocalDateTime.now())
            + IdUtil.fastSimpleUUID().substring(0, 6).toUpperCase();
    }

    /**
     * 校验并批量删除GIS用户标注点。
     *
     * @param ids     标注点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return markerMapper.deleteByIds(ids) > 0;
    }
}
