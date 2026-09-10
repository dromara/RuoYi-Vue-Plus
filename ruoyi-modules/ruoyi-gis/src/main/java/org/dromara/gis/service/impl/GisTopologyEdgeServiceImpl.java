package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisTopologyEdgeTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.IGisTopologyEdgeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS轻量拓扑边关系Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisTopologyEdgeServiceImpl implements IGisTopologyEdgeService {

    private final GisTopologyEdgeMapper topologyEdgeMapper;

    private final GisOutfallMapper outfallMapper;

    private final GisPipelineMapper pipelineMapper;

    private final GisPipelineNodeMapper pipelineNodeMapper;

    private final GisEnterpriseMapper enterpriseMapper;

    private final GisRiverMapper riverMapper;

    private final GisMonitorDeviceMapper monitorDeviceMapper;

    /**
     * 创建GIS轻量拓扑边关系服务。
     *
     * @param topologyEdgeMapper 拓扑边Mapper
     * @param outfallMapper      排口Mapper
     * @param pipelineMapper     管网Mapper
     * @param pipelineNodeMapper 排水节点Mapper
     * @param enterpriseMapper   排水户Mapper
     * @param riverMapper        河道Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     */
    public GisTopologyEdgeServiceImpl(GisTopologyEdgeMapper topologyEdgeMapper,
                                      GisOutfallMapper outfallMapper,
                                      GisPipelineMapper pipelineMapper,
                                      GisPipelineNodeMapper pipelineNodeMapper,
                                      GisEnterpriseMapper enterpriseMapper,
                                      GisRiverMapper riverMapper,
                                      GisMonitorDeviceMapper monitorDeviceMapper) {
        this.topologyEdgeMapper = topologyEdgeMapper;
        this.outfallMapper = outfallMapper;
        this.pipelineMapper = pipelineMapper;
        this.pipelineNodeMapper = pipelineNodeMapper;
        this.enterpriseMapper = enterpriseMapper;
        this.riverMapper = riverMapper;
        this.monitorDeviceMapper = monitorDeviceMapper;
    }

    /**
     * 查询GIS轻量拓扑边关系。
     *
     * @param edgeId 拓扑边ID
     * @return GIS轻量拓扑边关系
     */
    @Override
    public GisTopologyEdgeVo queryById(Long edgeId) {
        return fillDisplayFields(topologyEdgeMapper.selectVoById(edgeId));
    }

    /**
     * 分页查询GIS轻量拓扑边关系列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS轻量拓扑边关系分页列表
     */
    @Override
    public PageResult<GisTopologyEdgeVo> queryPageList(GisTopologyEdgeBo bo, PageQuery pageQuery) {
        Page<GisTopologyEdgeVo> result = topologyEdgeMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        List<GisTopologyEdgeVo> rows = result.getRecords().stream().map(this::fillDisplayFields).toList();
        return PageResult.build(rows, result.getTotal());
    }

    /**
     * 查询GIS轻量拓扑边关系列表。
     *
     * @param bo 查询条件
     * @return GIS轻量拓扑边关系列表
     */
    @Override
    public List<GisTopologyEdgeVo> queryList(GisTopologyEdgeBo bo) {
        return topologyEdgeMapper.selectVoList(buildQueryWrapper(bo)).stream()
            .map(this::fillDisplayFields)
            .toList();
    }

    /**
     * 构建GIS轻量拓扑边关系查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisTopologyEdge> buildQueryWrapper(GisTopologyEdgeBo bo) {
        GisTopologyEdgeBo query = bo == null ? new GisTopologyEdgeBo() : bo;
        return Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(StringUtils.isNotBlank(query.getSourceType()), GisTopologyEdge::getSourceType, query.getSourceType())
            .eq(query.getSourceId() != null, GisTopologyEdge::getSourceId, query.getSourceId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisTopologyEdge::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisTopologyEdge::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getEdgeType()), GisTopologyEdge::getEdgeType, query.getEdgeType())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisTopologyEdge::getStatus, query.getStatus())
            .and(StringUtils.isNotBlank(query.getKeyword()), item -> item
                .like(GisTopologyEdge::getFlowDirection, query.getKeyword())
                .or()
                .like(GisTopologyEdge::getRemark, query.getKeyword()))
            .orderByDesc(GisTopologyEdge::getUpdateTime)
            .orderByDesc(GisTopologyEdge::getEdgeId);
    }

    /**
     * 新增GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisTopologyEdgeBo bo) {
        GisTopologyEdge add = MapstructUtils.convert(bo, GisTopologyEdge.class);
        fillDefaultsBeforeInsert(add);
        validEntityBeforeSave(add);
        boolean result = topologyEdgeMapper.insert(add) > 0;
        if (result && bo != null) {
            bo.setEdgeId(add.getEdgeId());
        }
        return result;
    }

    /**
     * 修改GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisTopologyEdgeBo bo) {
        ensureEdgeExists(bo == null ? null : bo.getEdgeId());
        GisTopologyEdge update = MapstructUtils.convert(bo, GisTopologyEdge.class);
        validEntityBeforeSave(update);
        return topologyEdgeMapper.updateById(update) > 0;
    }

    /**
     * 修改GIS轻量拓扑边关系状态。
     *
     * @param edgeId 拓扑边ID
     * @param status 状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long edgeId, String status) {
        ensureEdgeExists(edgeId);
        GisValidationSupport.validStatus(status);
        GisTopologyEdge update = new GisTopologyEdge();
        update.setEdgeId(edgeId);
        update.setStatus(status);
        return topologyEdgeMapper.updateById(update) > 0;
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity GIS轻量拓扑边关系
     */
    private void fillDefaultsBeforeInsert(GisTopologyEdge entity) {
        if (entity == null) {
            return;
        }
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        }
        if (entity.getDeptId() == null) {
            entity.setDeptId(resolveObject(entity.getSourceType(), entity.getSourceId()).deptId());
        }
        if (entity.getDeptId() == null) {
            entity.setDeptId(LoginHelper.getDeptId());
        }
    }

    /**
     * 保存前校验GIS轻量拓扑边关系。
     *
     * @param entity GIS轻量拓扑边关系
     */
    private void validEntityBeforeSave(GisTopologyEdge entity) {
        if (entity == null) {
            throw new ServiceException("拓扑边不能为空");
        }
        validTopologyObjectType(entity.getSourceType());
        validTopologyObjectType(entity.getTargetType());
        if (entity.getSourceId() == null || entity.getTargetId() == null) {
            throw new ServiceException("拓扑对象ID不能为空");
        }
        if (entity.getSourceType().equals(entity.getTargetType()) && entity.getSourceId().equals(entity.getTargetId())) {
            throw new ServiceException("拓扑边不能关联自身");
        }
        validEdgeType(entity.getEdgeType());
        GisValidationSupport.validStatus(entity.getStatus());
        if (!resolveObject(entity.getSourceType(), entity.getSourceId()).exists()) {
            throw new ServiceException("起点对象不存在");
        }
        if (!resolveObject(entity.getTargetType(), entity.getTargetId()).exists()) {
            throw new ServiceException("终点对象不存在");
        }
        if (topologyEdgeMapper.existsEdge(entity.getSourceType(), entity.getSourceId(), entity.getTargetType(), entity.getTargetId(),
            entity.getEdgeType(), entity.getEdgeId())) {
            throw new ServiceException("拓扑边已存在");
        }
    }

    /**
     * 校验拓扑对象类型。
     *
     * @param objectType 拓扑对象类型
     */
    private void validTopologyObjectType(String objectType) {
        if (!GisMapBizTypeEnum.OUTFALL.getCode().equals(objectType)
            && !GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(objectType)
            && !GisMapBizTypeEnum.PIPELINE.getCode().equals(objectType)
            && !GisMapBizTypeEnum.ENTERPRISE.getCode().equals(objectType)
            && !GisMapBizTypeEnum.RIVER.getCode().equals(objectType)
            && !GisMapBizTypeEnum.MONITOR_DEVICE.getCode().equals(objectType)) {
            throw new ServiceException("拓扑对象类型不正确");
        }
    }

    /**
     * 校验拓扑关系类型。
     *
     * @param edgeType 关系类型
     */
    private void validEdgeType(String edgeType) {
        if (StringUtils.isBlank(edgeType) || !GisTopologyEdgeTypeEnum.isValid(edgeType)) {
            throw new ServiceException("拓扑关系类型不正确");
        }
    }

    /**
     * 校验拓扑边存在。
     *
     * @param edgeId 拓扑边ID
     * @return 拓扑边
     */
    private GisTopologyEdgeVo ensureEdgeExists(Long edgeId) {
        if (edgeId == null) {
            throw new ServiceException("拓扑边ID不能为空");
        }
        GisTopologyEdgeVo edge = topologyEdgeMapper.selectVoById(edgeId);
        if (edge == null) {
            throw new ServiceException("拓扑边不存在");
        }
        return edge;
    }

    /**
     * 校验并批量删除GIS轻量拓扑边关系。
     *
     * @param ids     拓扑边ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids != null && Boolean.TRUE.equals(isValid)) {
            ids.forEach(this::ensureEdgeExists);
        }
        List<GisTopologyEdge> records = topologyEdgeMapper.selectByIds(ids);
        return topologyEdgeMapper.deleteByIds(records.stream().map(GisTopologyEdge::getEdgeId).toList()) > 0;
    }

    /**
     * 补全起点和终点展示字段。
     *
     * @param edge 拓扑边
     * @return 拓扑边
     */
    private GisTopologyEdgeVo fillDisplayFields(GisTopologyEdgeVo edge) {
        if (edge == null) {
            return null;
        }
        TopologyObjectInfo source = resolveObject(edge.getSourceType(), edge.getSourceId());
        edge.setSourceName(source.name());
        edge.setSourceCode(source.code());
        edge.setSourceLocated(source.located());
        TopologyObjectInfo target = resolveObject(edge.getTargetType(), edge.getTargetId());
        edge.setTargetName(target.name());
        edge.setTargetCode(target.code());
        edge.setTargetLocated(target.located());
        return edge;
    }

    /**
     * 查询拓扑对象基础信息。
     *
     * @param objectType 对象类型
     * @param objectId   对象ID
     * @return 对象基础信息
     */
    private TopologyObjectInfo resolveObject(String objectType, Long objectId) {
        if (GisMapBizTypeEnum.OUTFALL.getCode().equals(objectType)) {
            GisOutfallVo outfall = outfallMapper.selectVoById(objectId);
            return outfall == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, outfall.getDeptId(), outfall.getOutfallName(), outfall.getOutfallCode(),
                    outfall.getLongitude() != null && outfall.getLatitude() != null);
        }
        if (GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(objectType)) {
            GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(objectId);
            return node == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, node.getDeptId(), node.getPipelineNodeName(), node.getNodeCode(),
                    node.getLongitude() != null && node.getLatitude() != null);
        }
        if (GisMapBizTypeEnum.PIPELINE.getCode().equals(objectType)) {
            GisPipelineVo pipeline = pipelineMapper.selectVoById(objectId);
            return pipeline == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, pipeline.getDeptId(), pipeline.getPipelineName(), pipeline.getPipelineCode(), false);
        }
        if (GisMapBizTypeEnum.ENTERPRISE.getCode().equals(objectType)) {
            GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(objectId);
            return enterprise == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, enterprise.getDeptId(), enterprise.getEnterpriseName(),
                    enterprise.getEnterpriseCode(), enterprise.getLongitude() != null && enterprise.getLatitude() != null);
        }
        if (GisMapBizTypeEnum.RIVER.getCode().equals(objectType)) {
            GisRiverVo river = riverMapper.selectVoById(objectId);
            return river == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, river.getDeptId(), river.getRiverName(), river.getRiverCode(), false);
        }
        if (GisMapBizTypeEnum.MONITOR_DEVICE.getCode().equals(objectType)) {
            GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(objectId);
            return device == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(true, device.getDeptId(), device.getDeviceName(), device.getDeviceCode(),
                    device.getLongitude() != null && device.getLatitude() != null);
        }
        return TopologyObjectInfo.missing(objectId);
    }

    /**
     * 拓扑对象基础信息。
     */
    private record TopologyObjectInfo(boolean exists, Long deptId, String name, String code, Boolean located) {

        /**
         * 构造缺失对象信息。
         *
         * @param objectId 对象ID
         * @return 缺失对象信息
         */
        private static TopologyObjectInfo missing(Long objectId) {
            String fallback = objectId == null ? null : String.valueOf(objectId);
            return new TopologyObjectInfo(false, null, fallback, fallback, false);
        }
    }
}
