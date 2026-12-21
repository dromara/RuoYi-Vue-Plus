package org.dromara.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.CopyUtils;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.system.api.PostService;
import org.dromara.system.api.domain.PostDTO;
import org.dromara.system.domain.SysPost;
import org.dromara.system.domain.SysUserPost;
import org.dromara.system.domain.bo.SysPostBo;
import org.dromara.system.domain.vo.SysPostVo;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysPostMapper;
import org.dromara.system.mapper.SysUserPostMapper;
import org.dromara.system.service.ISysPostService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 岗位信息 服务层处理
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Service
public class SysPostServiceImpl implements ISysPostService, PostService {

    private final SysPostMapper postMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserPostMapper userPostMapper;

    /**
     * 分页查询岗位列表
     *
     * @param post      查询条件
     * @param pageQuery 分页参数
     * @return 岗位分页列表
     */
    @Override
    public PageResult<SysPostVo> selectPagePostList(SysPostBo post, PageQuery pageQuery) {
        Page<SysPostVo> page = postMapper.selectPagePostList(pageQuery.build(), buildQueryWrapper(post));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    /**
     * 查询岗位信息集合
     *
     * @param post 岗位信息
     * @return 岗位信息集合
     */
    @Override
    public List<SysPostVo> selectPostList(SysPostBo post) {
        return postMapper.selectVoList(buildQueryWrapper(post));
    }

    /**
     * 查询用户所属岗位组
     *
     * @param userId 用户ID
     * @return 岗位ID
     */
    @Override
    public List<SysPostVo> selectPostsByUserId(Long userId) {
        return postMapper.selectPostsByUserId(userId);
    }

    /**
     * 根据查询条件构建查询包装器
     *
     * @param bo 查询条件对象
     * @return 构建好的查询包装器
     */
    private Wrapper<SysPost> buildQueryWrapper(SysPostBo bo) {
        Map<String, Object> params = bo.getParams();
        var wrapper = postMapper.lambda()
            .likeIfText(SysPost::getPostCode, bo.getPostCode())
            .likeIfText(SysPost::getPostCategory, bo.getPostCategory())
            .likeIfText(SysPost::getPostName, bo.getPostName())
            .eqIfText(SysPost::getStatus, bo.getStatus())
            .betweenParams(SysPost::getCreateTime, params, "beginTime", "endTime")
            .orderByAsc(SysPost::getPostSort);
        if (ObjectUtil.isNotNull(bo.getDeptId())) {
            //优先单部门搜索
            wrapper.eq(SysPost::getDeptId, bo.getDeptId());
        } else if (ObjectUtil.isNotNull(bo.getBelongDeptId())) {
            //部门树搜索
            wrapper.and(x -> {
                List<Long> deptIds = deptMapper.selectDeptAndChildById(bo.getBelongDeptId());
                x.in(SysPost::getDeptId, deptIds);
            });
        }
        return wrapper;
    }

    /**
     * 查询所有岗位
     *
     * @return 岗位列表
     */
    @Override
    public List<SysPostVo> selectPostAll() {
        return postMapper.lambda().voList();
    }

    /**
     * 通过岗位ID查询岗位信息
     *
     * @param postId 岗位ID
     * @return 角色对象信息
     */
    @Override
    public SysPostVo selectPostById(Long postId) {
        return postMapper.selectVoById(postId);
    }

    /**
     * 根据用户ID获取岗位选择框列表
     *
     * @param userId 用户ID
     * @return 选中岗位ID列表
     */
    @Override
    public List<Long> selectPostListByUserId(Long userId) {
        List<SysPostVo> list = postMapper.selectPostsByUserId(userId);
        return StreamUtils.toList(list, SysPostVo::getPostId);
    }

    /**
     * 通过岗位ID串查询岗位
     *
     * @param postIds 岗位id串
     * @return 岗位列表信息
     */
    @Override
    public List<SysPostVo> selectPostByIds(Collection<Long> postIds) {
        return postMapper.lambda()
            .select(SysPost::getPostId, SysPost::getPostName, SysPost::getPostCode)
            .eq(SysPost::getStatus, SystemConstants.NORMAL)
            .in(CollUtil.isNotEmpty(postIds), SysPost::getPostId, postIds)
            .voList();
    }

    /**
     * 校验岗位名称是否唯一
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    public boolean checkPostNameUnique(SysPostBo post) {
        boolean exist = postMapper.lambda()
            .eq(SysPost::getPostName, post.getPostName())
            .eq(SysPost::getDeptId, post.getDeptId())
            .neIfPresent(SysPost::getPostId, post.getPostId())
            .exists();
        return !exist;
    }

    /**
     * 校验岗位编码是否唯一
     *
     * @param post 岗位信息
     * @return 结果
     */
    @Override
    public boolean checkPostCodeUnique(SysPostBo post) {
        boolean exist = postMapper.lambda()
            .eq(SysPost::getPostCode, post.getPostCode())
            .neIfPresent(SysPost::getPostId, post.getPostId())
            .exists();
        return !exist;
    }

    /**
     * 通过岗位ID查询岗位使用数量
     *
     * @param postId 岗位ID
     * @return 结果
     */
    @Override
    public long countUserPostById(Long postId) {
        return userPostMapper.lambda().eq(SysUserPost::getPostId, postId).count();
    }

    /**
     * 通过部门ID查询岗位使用数量
     *
     * @param deptId 部门id
     * @return 结果
     */
    @Override
    public long countPostByDeptId(Long deptId) {
        return postMapper.lambda().eq(SysPost::getDeptId, deptId).count();
    }

    /**
     * 删除岗位信息
     *
     * @param postId 岗位ID
     * @return 结果
     */
    @Override
    public int deletePostById(Long postId) {
        return deletePostByIds(Collections.singletonList(postId));
    }

    /**
     * 批量删除岗位信息
     *
     * @param postIds 需要删除的岗位ID
     * @return 结果
     */
    @Override
    public int deletePostByIds(Collection<Long> postIds) {
        List<SysPost> list = postMapper.selectByIds(postIds);
        Set<Long> assignedPostIds = new HashSet<>(userPostMapper.lambda()
            .select(SysUserPost::getPostId)
            .in(SysUserPost::getPostId, postIds)
            .list().stream().map(SysUserPost::getPostId).toList());
        for (SysPost post : list) {
            if (assignedPostIds.contains(post.getPostId())) {
                throw new ServiceException("{}已分配，不能删除!", post.getPostName());
            }
        }
        return postMapper.deleteByIds(postIds);
    }

    /**
     * 新增保存岗位信息
     *
     * @param bo 岗位信息
     * @return 结果
     */
    @Override
    public int insertPost(SysPostBo bo) {
        SysPost post = CopyUtils.copy(bo, SysPost.class);
        return postMapper.insert(post);
    }

    /**
     * 修改保存岗位信息
     *
     * @param bo 岗位信息
     * @return 结果
     */
    @Override
    public int updatePost(SysPostBo bo) {
        SysPost post = CopyUtils.copy(bo, SysPost.class);
        return postMapper.updateById(post);
    }

    /**
     * 根据岗位 ID 列表查询岗位名称映射关系
     *
     * @param postIds 岗位 ID 列表
     * @return Map，其中 key 为岗位 ID，value 为对应的岗位名称
     */
    @Override
    public Map<Long, String> selectPostNamesByIds(Collection<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return Collections.emptyMap();
        }
        List<SysPost> list = postMapper.lambda()
            .select(SysPost::getPostId, SysPost::getPostName)
            .in(SysPost::getPostId, postIds)
            .list();
        return StreamUtils.toMap(list, SysPost::getPostId, SysPost::getPostName);
    }

    /**
     * 根据岗位ID查询岗位信息
     *
     * @param postId 岗位ID
     * @return 岗位信息，包含停用数据
     */
    @Override
    public PostDTO selectById(Long postId) {
        if (postId == null) {
            return null;
        }
        SysPost post = postMapper.selectById(postId);
        return CopyUtils.copy(post, PostDTO.class);
    }

    /**
     * 根据ID集合查询岗位
     *
     * @param postIds 岗位ID 集合
     * @return 查询范围内的岗位列表
     */
    @Override
    public List<PostDTO> selectListByIds(Collection<Long> postIds) {
        if (CollUtil.isEmpty(postIds)) {
            return List.of();
        }
        List<SysPost> list = postMapper.lambda()
            .in(SysPost::getPostId, postIds)
            .orderByAsc(SysPost::getPostSort, SysPost::getPostId)
            .list();
        return CopyUtils.copy(list, PostDTO.class);
    }

    /**
     * 查询用户关联的岗位
     *
     * @param userId 用户ID
     * @return 用户关联的岗位列表
     */
    @Override
    public List<PostDTO> selectListByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<SysPostVo> list = postMapper.selectPostsByUserId(userId);
        return CopyUtils.copy(list, PostDTO.class);
    }

    /**
     * 根据部门ID查询岗位列表
     *
     * @param deptId 部门ID
     * @return 指定部门的岗位列表
     */
    @Override
    public List<PostDTO> selectListByDeptId(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        List<SysPost> list = postMapper.lambda()
            .eq(SysPost::getDeptId, deptId)
            .orderByAsc(SysPost::getPostSort, SysPost::getPostId)
            .list();
        return CopyUtils.copy(list, PostDTO.class);
    }

}
