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
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisRiverLevelEnum;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisRiverService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 河道基础信息Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisRiverServiceImpl implements IGisRiverService {

    private final GisRiverMapper riverMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final BusinessCodeService businessCodeService;

    /**
     * 查询河道基础信息。
     *
     * @param riverId 河道ID
     * @return 河道基础信息
     */
    @Override
    public GisRiverVo queryById(Long riverId) {
        return riverMapper.selectVoById(riverId);
    }

    /**
     * 分页查询河道基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 河道基础信息分页列表
     */
    @Override
    public PageResult<GisRiverVo> queryPageList(GisRiverBo bo, PageQuery pageQuery) {
        Page<GisRiverVo> result = riverMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询河道基础信息列表。
     *
     * @param bo 查询条件
     * @return 河道基础信息列表
     */
    @Override
    public List<GisRiverVo> queryList(GisRiverBo bo) {
        return riverMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建河道查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisRiver> buildQueryWrapper(GisRiverBo bo) {
        return Wrappers.lambdaQuery(GisRiver.class)
            .like(StringUtils.isNotBlank(bo.getRiverName()), GisRiver::getRiverName, bo.getRiverName())
            .eq(StringUtils.isNotBlank(bo.getRiverCode()), GisRiver::getRiverCode, bo.getRiverCode())
            .eq(StringUtils.isNotBlank(bo.getRiverLevel()), GisRiver::getRiverLevel, bo.getRiverLevel())
            .eq(bo.getDeptId() != null, GisRiver::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisRiver::getStatus, bo.getStatus())
            .orderByAsc(GisRiver::getRiverId);
    }

    /**
     * 新增河道基础信息。
     *
     * @param bo 河道基础信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisRiverBo bo) {
        GisRiver add = MapstructUtils.convert(bo, GisRiver.class);
        if (add != null) {
            add.setRiverCode(GisBusinessCodeSupport.generateWhenBlank(add.getRiverCode(), businessCodeService,
                GisMapBizTypeEnum.RIVER, code -> riverMapper.existsByRiverCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = riverMapper.insert(add) > 0;
        if (flag) {
            bo.setRiverId(add.getRiverId());
        }
        return flag;
    }

    /**
     * 修改河道基础信息。
     *
     * @param bo 河道基础信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisRiverBo bo) {
        GisRiver update = MapstructUtils.convert(bo, GisRiver.class);
        validEntityBeforeSave(update);
        return riverMapper.updateById(update) > 0;
    }

    /**
     * 修改河道状态。
     *
     * @param riverId 河道ID
     * @param status  状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long riverId, String status) {
        GisValidationSupport.validStatus(status);
        GisRiver update = new GisRiver();
        update.setRiverId(riverId);
        update.setStatus(status);
        return riverMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验河道基础信息。
     *
     * @param entity 河道基础信息
     */
    private void validEntityBeforeSave(GisRiver entity) {
        if (entity == null) {
            throw new ServiceException("河道信息不能为空");
        }
        if (StringUtils.isBlank(entity.getRiverName())) {
            throw new ServiceException("河道名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getRiverCode())
            && riverMapper.existsByRiverCode(entity.getRiverCode(), entity.getRiverId())) {
            throw new ServiceException("河道编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getRiverLevel()) && !GisRiverLevelEnum.isValid(entity.getRiverLevel())) {
            throw new ServiceException("河道等级不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validNonNegative(entity.getLength(), "河道长度");
        GisValidationSupport.validNonNegative(entity.getBasinArea(), "流域面积");
    }

    /**
     * 校验并批量删除河道基础信息。
     *
     * @param ids     河道ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisRiver> records = riverMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            for (GisRiver record : records) {
                if (hasAssociatedData(record.getRiverId())) {
                    throw new ServiceException("河道存在关联数据，不允许删除");
                }
            }
        }
        boolean result = riverMapper.deleteByIds(records.stream().map(GisRiver::getRiverId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisRiver::getRiverCode, businessCodeService,
                GisMapBizTypeEnum.RIVER);
        }
        return result;
    }

    /**
     * 判断河道是否存在排口或水利设施等关联数据。
     *
     * @param riverId 河道ID
     * @return true 表示存在关联数据
     */
    private boolean hasAssociatedData(Long riverId) {
        return outfallMapper.countByTarget(GisDeviceBindTargetTypeEnum.RIVER.getCode(), riverId) > 0
            || hydraulicFacilityMapper.countByRiverId(riverId) > 0;
    }
}
