package org.dromara.system.reference;

import org.dromara.system.api.reference.OssReferenceContributor;
import org.dromara.system.api.reference.OssReferencePoint;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OSS 引用点注册表。
 *
 * <p>聚合全部 {@link OssReferenceContributor} 声明的引用点，作为反向查询（某 ossId 是否被业务引用）的
 * 唯一数据来源。编码重复时直接启动失败，避免同一个引用点被重复统计或静默覆盖。</p>
 *
 * @author Liu Hao
 */
@Component
public class OssReferenceRegistry {

    /**
     * 去重后的引用点列表，保持声明顺序。
     */
    private final List<OssReferencePoint> points;

    /**
     * 由 Spring 注入全部引用点贡献者。
     *
     * <p>使用 {@link ObjectProvider} 而非直接注入 List：没有任何贡献者时也能正常启动。</p>
     *
     * @param contributors 引用点贡献者
     */
    @Autowired
    public OssReferenceRegistry(ObjectProvider<OssReferenceContributor> contributors) {
        this(contributors.stream().toList());
    }

    /**
     * 构造注册表，主要用于单元测试。
     *
     * @param contributors 引用点贡献者
     */
    public OssReferenceRegistry(List<OssReferenceContributor> contributors) {
        Map<String, OssReferencePoint> merged = new LinkedHashMap<>();
        if (contributors != null) {
            for (OssReferenceContributor contributor : contributors) {
                if (contributor == null || contributor.points() == null) {
                    continue;
                }
                for (OssReferencePoint point : contributor.points()) {
                    OssReferencePoint exists = merged.putIfAbsent(point.code(), point);
                    if (exists != null) {
                        throw new IllegalStateException("OSS引用点编码重复: " + point.code());
                    }
                }
            }
        }
        this.points = List.copyOf(merged.values());
    }

    /**
     * 获取全部已登记的引用点。
     *
     * @return 引用点列表
     */
    public List<OssReferencePoint> points() {
        return points;
    }

    /**
     * 是否存在任何已登记的引用点。
     *
     * @return true 表示存在引用点
     */
    public boolean isEmpty() {
        return points.isEmpty();
    }
}
