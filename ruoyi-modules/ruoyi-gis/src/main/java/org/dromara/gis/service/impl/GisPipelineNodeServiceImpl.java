package org.dromara.gis.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 排水节点Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Slf4j
@Service
public class GisPipelineNodeServiceImpl implements IGisPipelineNodeService {

    private static final int IMPORT_BATCH_SIZE = 500;

    /**
     * 入库进度日志输出间隔（条）。
     */
    private static final int IMPORT_PROGRESS_INTERVAL = 5_000;

    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final BusinessCodeService businessCodeService;
    private final GisParkDeptResolver parkDeptResolver;
    private final IGisInspectionRecordService inspectionRecordService;

    /**
     * 查询排水节点。
     *
     * @param nodeId 排水节点ID
     * @return 排水节点
     */
    @Override
    public GisPipelineNodeVo queryById(Long nodeId) {
        GisPipelineNodeVo vo = pipelineNodeMapper.selectVoById(nodeId);
        relationResponseAssembler.enrichPipelineNodes(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询排水节点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排水节点分页列表
     */
    @Override
    public PageResult<GisPipelineNodeVo> queryPageList(GisPipelineNodeBo bo, PageQuery pageQuery) {
        Page<GisPipelineNodeVo> result = pipelineNodeMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichPipelineNodes(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询排水节点列表。
     *
     * @param bo 查询条件
     * @return 排水节点列表
     */
    @Override
    public List<GisPipelineNodeVo> queryList(GisPipelineNodeBo bo) {
        List<GisPipelineNodeVo> records = pipelineNodeMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichPipelineNodes(records);
        return records;
    }

    /**
     * 构建排水节点查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisPipelineNode> buildQueryWrapper(GisPipelineNodeBo bo) {
        return Wrappers.lambdaQuery(GisPipelineNode.class)
            .like(StringUtils.isNotBlank(bo.getPipelineNodeName()), GisPipelineNode::getPipelineNodeName,
                bo.getPipelineNodeName())
            .eq(StringUtils.isNotBlank(bo.getNodeCode()), GisPipelineNode::getNodeCode, bo.getNodeCode())
            .eq(StringUtils.isNotBlank(bo.getNodeType()), GisPipelineNode::getNodeType, bo.getNodeType())
            .eq(bo.getDeptId() != null, GisPipelineNode::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisPipelineNode::getStatus, bo.getStatus())
            .orderByAsc(GisPipelineNode::getNodeId);
    }

    /**
     * 新增排水节点。
     *
     * @param bo 排水节点
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisPipelineNodeBo bo) {
        GisPipelineNode add = MapstructUtils.convert(bo, GisPipelineNode.class);
        if (add != null) {
            add.setNodeCode(GisBusinessCodeSupport.generateWhenBlank(add.getNodeCode(), businessCodeService,
                GisMapBizTypeEnum.PIPELINE_NODE, code -> pipelineNodeMapper.existsByNodeCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = pipelineNodeMapper.insert(add) > 0;
        if (flag) {
            bo.setNodeId(add.getNodeId());
        }
        return flag;
    }

    /**
     * 修改排水节点。
     *
     * @param bo 排水节点
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisPipelineNodeBo bo) {
        GisPipelineNode update = MapstructUtils.convert(bo, GisPipelineNode.class);
        validEntityBeforeSave(update);
        return pipelineNodeMapper.updateById(update) > 0;
    }

    /**
     * 修改排水节点状态。
     *
     * @param nodeId 排水节点ID
     * @param status 状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long nodeId, String status) {
        GisValidationSupport.validStatus(status);
        GisPipelineNode update = new GisPipelineNode();
        update.setNodeId(nodeId);
        update.setStatus(status);
        return pipelineNodeMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验排水节点。
     *
     * @param entity 排水节点
     */
    private void validEntityBeforeSave(GisPipelineNode entity) {
        if (entity == null) {
            throw new ServiceException("节点信息不能为空");
        }
        if (StringUtils.isBlank(entity.getPipelineNodeName())) {
            throw new ServiceException("节点名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getNodeCode())
            && pipelineNodeMapper.existsByNodeCode(entity.getNodeCode(), entity.getNodeId())) {
            throw new ServiceException("节点编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getNodeType()) && !GisPipelineNodeTypeEnum.isValid(entity.getNodeType())) {
            throw new ServiceException("节点类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
        GisValidationSupport.validNonNegative(entity.getWellDepth(), "井深");
        GisValidationSupport.validNonNegative(entity.getPipeDiameter(), "管径");
        GisValidationSupport.validNonNegative(entity.getBottomElevation(), "井底高程");
        GisValidationSupport.validNonNegative(entity.getGroundElevation(), "地面高程");
        GisValidationSupport.validNonNegative(entity.getInletCount(), "接入管数量");
        GisValidationSupport.validNonNegative(entity.getOutletCount(), "接出管数量");
    }

    /**
     * 校验并批量删除排水节点。
     *
     * @param ids     排水节点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisPipelineNode> records = pipelineNodeMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            validBeforeDelete(records);
        }
        boolean result = pipelineNodeMapper.deleteByIds(records.stream().map(GisPipelineNode::getNodeId).toList()) > 0;
        if (result) {
            inspectionRecordService.deleteByBiz(GisInspectionBizTypeEnum.PIPELINE_NODE.getCode(),
                records.stream().map(GisPipelineNode::getNodeId).toList());
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisPipelineNode::getNodeCode, businessCodeService,
                GisMapBizTypeEnum.PIPELINE_NODE);
        }
        return result;
    }

    @Override
    public Boolean importExcelRow(PipelineNodeExcelBo bo) {
        return importExcelRows(List.of(bo));
    }

    @Override
    public Boolean importExcelRows(List<PipelineNodeExcelBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return true;
        }
        Long deptId = parkDeptResolver.resolveCurrentParkDeptId();
        List<GisPipelineNode> pipelineNodes = rows.stream()
            .map(bo -> buildImportedNode(bo, deptId))
            .toList();
        for (int fromIndex = 0; fromIndex < pipelineNodes.size(); fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, pipelineNodes.size());
            saveImportedNodesByCode(pipelineNodes.subList(fromIndex, toIndex));
        }
        return true;
    }

    /**
     * SHP 导入管点批量入库：编码已存在跳过，批内编码去重（首条胜出），分批插入。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importShpNodes(List<GisPipelineNode> nodes) {
        if (CollUtil.isEmpty(nodes)) {
            return 0;
        }
        Map<String, GisPipelineNode> uniqueNodes = new LinkedHashMap<>();
        nodes.forEach(node -> uniqueNodes.putIfAbsent(node.getNodeCode(), node));
        List<GisPipelineNode> uniqueList = new ArrayList<>(uniqueNodes.values());
        Long deptId = parkDeptResolver.resolveCurrentParkDeptId();
        long importStart = System.currentTimeMillis();
        int inserted = 0;
        int processed = 0;
        int lastLogged = 0;
        int total = uniqueList.size();
        log.info("【importShpNodes】管点入库开始: 共 {} 条（批内去重后）", total);
        for (int fromIndex = 0; fromIndex < total; fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, total);
            List<GisPipelineNode> batch = uniqueList.subList(fromIndex, toIndex);
            batch.forEach(node -> {
                node.setDeptId(deptId);
                node.setStatus(SystemConstants.NORMAL);
            });
            Set<String> batchCodes = batch.stream()
                .map(GisPipelineNode::getNodeCode)
                .collect(Collectors.toSet());
            Set<String> existingCodes = pipelineNodeMapper.selectList(Wrappers.lambdaQuery(GisPipelineNode.class)
                    .in(GisPipelineNode::getNodeCode, batchCodes))
                .stream()
                .map(GisPipelineNode::getNodeCode)
                .collect(Collectors.toSet());
            List<GisPipelineNode> toInsert = batch.stream()
                .filter(node -> !existingCodes.contains(node.getNodeCode()))
                .toList();
            if (!toInsert.isEmpty()) {
                pipelineNodeMapper.insertBatch(toInsert, IMPORT_BATCH_SIZE);
                inserted += toInsert.size();
            }
            processed = toIndex;
            if (processed - lastLogged >= IMPORT_PROGRESS_INTERVAL || processed >= total) {
                log.info("【importShpNodes】管点入库进度: {}/{} (已插入 {})", processed, total, inserted);
                lastLogged = processed;
            }
        }
        log.info("【importShpNodes】管点入库完成: 插入 {}, 跳过重复 {}, 耗时 {}ms",
            inserted, total - inserted, System.currentTimeMillis() - importStart);
        return inserted;
    }

    /**
     * 构建导入节点实体。
     *
     * @param bo     管线节点Excel行
     * @param deptId 当前部门ID
     * @return 节点实体
     */
    private GisPipelineNode buildImportedNode(PipelineNodeExcelBo bo, Long deptId) {
        GisPipelineNode gisPipelineNode = new GisPipelineNode();
        gisPipelineNode.setNodeId(IdUtil.getSnowflakeNextId());
        gisPipelineNode.setDeptId(deptId);
        gisPipelineNode.setNodeCode(bo.getPointNo());
        gisPipelineNode.setPipelineNodeName(StringUtils.isNotBlank(bo.getNodeName()) ? bo.getNodeName() : bo.getAnnex());
        gisPipelineNode.setNodeType(bo.getType());
        gisPipelineNode.setLatitude(bo.getY());
        gisPipelineNode.setLongitude(bo.getX());
        gisPipelineNode.setWellDepth(bo.getWellDepth());
        gisPipelineNode.setChamberSize(String.valueOf(bo.getCoverSize()));
        gisPipelineNode.setGroundElevation(bo.getGroundElevation());
        gisPipelineNode.setStatus(SystemConstants.NORMAL);
        return gisPipelineNode;
    }

    /**
     * 按节点编号批量保存导入节点。
     *
     * @param pipelineNodes 导入节点列表
     */
    private void saveImportedNodesByCode(List<GisPipelineNode> pipelineNodes) {
        Map<String, GisPipelineNode> importingMap = new LinkedHashMap<>();
        pipelineNodes.forEach(pipelineNode -> importingMap.put(pipelineNode.getNodeCode(), pipelineNode));
        if (importingMap.isEmpty()) {
            return;
        }
        List<GisPipelineNode> existingRecords = pipelineNodeMapper.selectList(Wrappers.lambdaQuery(GisPipelineNode.class)
            .in(GisPipelineNode::getNodeCode, importingMap.keySet()));
        Map<String, GisPipelineNode> existingMap = new HashMap<>();
        if (existingRecords != null) {
            existingRecords.forEach(item -> existingMap.put(item.getNodeCode(), item));
        }
        List<GisPipelineNode> insertRecords = new ArrayList<>();
        List<GisPipelineNode> updateRecords = new ArrayList<>();
        importingMap.forEach((nodeCode, pipelineNode) -> {
            GisPipelineNode existing = existingMap.get(nodeCode);
            if (existing == null) {
                insertRecords.add(pipelineNode);
                return;
            }
            pipelineNode.setNodeId(existing.getNodeId());
            updateRecords.add(pipelineNode);
        });
        if (!insertRecords.isEmpty()) {
            pipelineNodeMapper.insertBatch(insertRecords, IMPORT_BATCH_SIZE);
        }
        if (!updateRecords.isEmpty()) {
            pipelineNodeMapper.updateBatchById(updateRecords, IMPORT_BATCH_SIZE);
        }
    }

    /**
     * 删除前校验节点是否被管网起终点引用。
     *
     * @param records 待删除节点
     */
    private void validBeforeDelete(List<GisPipelineNode> records) {
        for (GisPipelineNode record : records) {
            if (StringUtils.isNotBlank(record.getNodeCode())
                && pipelineMapper.existsByEndpointNodeCode(record.getNodeCode())) {
                throw new ServiceException("节点已被管网引用，不允许删除");
            }
        }
    }
}
