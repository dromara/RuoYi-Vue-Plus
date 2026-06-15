package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisPopupConfig;
import org.dromara.gis.domain.bo.GisPopupConfigBo;
import org.dromara.gis.domain.vo.GisPopupConfigVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisFlagEnum;
import org.dromara.gis.enums.GisPopupDataSourceEnum;
import org.dromara.gis.mapper.GisPopupConfigMapper;
import org.dromara.gis.service.IGisPopupConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS弹窗配置 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisPopupConfigServiceImpl implements IGisPopupConfigService {

    private static final long ROOT_PARENT_ID = 0L;

    private final GisPopupConfigMapper popupConfigMapper;

    @Override
    public GisPopupConfigVo queryById(Long configId) {
        return popupConfigMapper.selectVoById(configId);
    }

    @Override
    public PageResult<GisPopupConfigVo> queryPageList(GisPopupConfigBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisPopupConfig> lqw = buildQueryWrapper(bo);
        Page<GisPopupConfigVo> result = popupConfigMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisPopupConfigVo> queryList(GisPopupConfigBo bo) {
        LambdaQueryWrapper<GisPopupConfig> lqw = buildQueryWrapper(bo);
        return popupConfigMapper.selectVoList(lqw);
    }

    @Override
    public List<GisPopupConfigVo> queryConfigTree(String featureType) {
        LambdaQueryWrapper<GisPopupConfig> lqw = QueryBuilder.lambda(GisPopupConfig.class)
            .eq(GisPopupConfig::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .and(wrapper -> wrapper
                .isNull(GisPopupConfig::getFeatureType)
                .or()
                .eq(GisPopupConfig::getFeatureType, featureType))
            .orderByAsc(GisPopupConfig::getSortOrder)
            .orderByAsc(GisPopupConfig::getConfigId)
            .build();
        return buildTree(popupConfigMapper.selectVoList(lqw));
    }

    private LambdaQueryWrapper<GisPopupConfig> buildQueryWrapper(GisPopupConfigBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisPopupConfig.class)
            .eqIfPresent(GisPopupConfig::getParentId, bo.getParentId())
            .eqIfText(GisPopupConfig::getConfigCode, bo.getConfigCode())
            .likeIfText(GisPopupConfig::getConfigName, bo.getConfigName())
            .eqIfText(GisPopupConfig::getFeatureType, bo.getFeatureType())
            .eqIfText(GisPopupConfig::getDisplayType, bo.getDisplayType())
            .eqIfText(GisPopupConfig::getDataSource, bo.getDataSource())
            .eqIfText(GisPopupConfig::getDefaultVisible, bo.getDefaultVisible())
            .eqIfText(GisPopupConfig::getStatus, bo.getStatus())
            .betweenParams(GisPopupConfig::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByAsc(GisPopupConfig::getParentId)
            .orderByAsc(GisPopupConfig::getSortOrder)
            .orderByAsc(GisPopupConfig::getConfigId)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisPopupConfigBo bo) {
        GisPopupConfig config = MapstructUtils.convert(bo, GisPopupConfig.class);
        validEntityBeforeSave(config);
        return popupConfigMapper.insert(config) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisPopupConfigBo bo) {
        GisPopupConfig config = MapstructUtils.convert(bo, GisPopupConfig.class);
        validEntityBeforeSave(config);
        return popupConfigMapper.updateById(config) > 0;
    }

    private void validEntityBeforeSave(GisPopupConfig config) {
        if (config.getParentId() == null) {
            config.setParentId(ROOT_PARENT_ID);
        }
        if (config.getConfigId() != null && config.getConfigId().equals(config.getParentId())) {
            throw new ServiceException("父级配置不能选择自身");
        }
        if (config.getSortOrder() == null) {
            config.setSortOrder(0);
        }
        if (config.getDataSource() == null) {
            config.setDataSource(GisPopupDataSourceEnum.STATIC.getCode());
        }
        if (config.getDefaultVisible() == null) {
            config.setDefaultVisible(GisFlagEnum.YES.getCode());
        }
        if (config.getStatus() == null) {
            config.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        }
        if (popupConfigMapper.existsByConfigCode(config.getFeatureType(), config.getParentId(), config.getConfigCode(), config.getConfigId())) {
            throw new ServiceException("同级弹窗配置编码已存在");
        }
        fillTreePath(config);
    }

    private void fillTreePath(GisPopupConfig config) {
        if (config.getParentId() == null || ROOT_PARENT_ID == config.getParentId()) {
            config.setTreePath("0");
            return;
        }
        GisPopupConfig parent = popupConfigMapper.selectById(config.getParentId());
        if (parent == null) {
            throw new ServiceException("父级配置不存在");
        }
        config.setTreePath(parent.getTreePath() + "," + parent.getConfigId());
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (Boolean.TRUE.equals(isValid)) {
            for (Long id : ids) {
                if (popupConfigMapper.countByParentId(id) > 0) {
                    throw new ServiceException("存在子级配置，不能删除");
                }
            }
        }
        return popupConfigMapper.deleteByIds(ids) > 0;
    }

    private List<GisPopupConfigVo> buildTree(List<GisPopupConfigVo> configs) {
        configs.forEach(config -> config.setChildren(new ArrayList<>()));
        Map<Long, GisPopupConfigVo> configMap = new LinkedHashMap<>();
        for (GisPopupConfigVo config : configs) {
            configMap.put(config.getConfigId(), config);
        }

        List<GisPopupConfigVo> roots = new ArrayList<>();
        for (GisPopupConfigVo config : configs) {
            Long parentId = config.getParentId();
            if (parentId == null || ROOT_PARENT_ID == parentId || !configMap.containsKey(parentId)) {
                roots.add(config);
                continue;
            }
            configMap.get(parentId).getChildren().add(config);
        }
        sortTree(roots);
        return roots;
    }

    private void sortTree(List<GisPopupConfigVo> configs) {
        configs.sort(Comparator
            .comparing(GisPopupConfigVo::getSortOrder, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(GisPopupConfigVo::getConfigId, Comparator.nullsLast(Long::compareTo)));
        for (GisPopupConfigVo config : configs) {
            if (config.getChildren() != null && !config.getChildren().isEmpty()) {
                sortTree(config.getChildren());
            }
        }
    }
}
