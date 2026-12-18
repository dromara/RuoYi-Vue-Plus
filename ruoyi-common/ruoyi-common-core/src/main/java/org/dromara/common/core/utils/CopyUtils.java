package org.dromara.common.core.utils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.MethodVisitor;
import net.bytebuddy.jar.asm.Opcodes;
import net.bytebuddy.jar.asm.Type;
import net.bytebuddy.jar.asm.Label;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 使用 Byte Buddy 生成并缓存对象属性复制器。
 *
 * <h2>复制原理</h2>
 * <ul>
 *   <li>首次复制某对 Bean 类型时，通过反射匹配 getter 和 setter，结合已注册的字段映射，
 *       生成直接调用这些方法的字节码。后续通过 {@link ClassValue} 按来源运行时类型定位缓存，
 *       再按目标类型复用复制器。重新注册规则会使该类型对的缓存失效。</li>
 *   <li>批量复制 List 或转换 Map 属性值时，相邻同类型的 Bean 复用当前复制器，
 *       减少逐项查询缓存的开销。</li>
 *   <li>Map 转 Bean 时按键匹配已缓存的目标 setter。嵌套属性路径在配置时解析为
 *       {@link MethodHandle}，复制时沿路径取值，并按需调用自定义转换函数。</li>
 * </ul>
 *
 * <h2>性能测试（2026-12-16，JDK 21）</h2>
 * <table>
 *   <caption>SysUserBo 转 SysUser，14 个字段，手写 getter/setter 与 CopyUtils.copy 的整次调用耗时</caption>
 *   <thead><tr><th>场景</th><th>元素总数</th><th>手写赋值</th><th>CopyUtils</th></tr></thead>
 *   <tbody>
 *     <tr><td>单对象</td><td>1</td><td>18.5 ns</td><td>15.7 ns</td></tr>
 *     <tr><td>List 转 List</td><td>32</td><td>0.675 μs</td><td>0.732 μs</td></tr>
 *     <tr><td>List 转 List</td><td>1,024</td><td>19.940 μs</td><td>21.195 μs</td></tr>
 *     <tr><td>嵌套 List</td><td>32</td><td>0.734 μs</td><td>0.812 μs</td></tr>
 *     <tr><td>嵌套 List</td><td>1,024</td><td>23.202 μs</td><td>26.481 μs</td></tr>
 *     <tr><td>List 按 userId 转 Map</td><td>32</td><td>0.888 μs</td><td>1.078 μs</td></tr>
 *     <tr><td>List 按 userId 转 Map</td><td>1,024</td><td>33.895 μs</td><td>41.894 μs</td></tr>
 *   </tbody>
 * </table>
 * <p>测试用例为 ruoyi-system 中的 ObjectCopyComparisonTest。嵌套列表均由外层循环分为
 * 4 个等长子列表，分别转换。按键建表均预分配 LinkedHashMap，手写版本直接调用 getUserId()。</p>
 * <p>使用 3 个独立 JVM，堆大小固定为 512 MiB。每组先校验结果相等，
 * 再预热 6 轮、交替计时 9 轮，先取各 JVM 的中位数，再取三者的中位数。
 * 数据来自本地循环测试，未使用 JMH，不包含首次生成复制器的成本。
 * 结果受 JIT 和 GC 影响，单次排名不能说明一种实现总是更快。</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CopyUtils {

    private static final ClassValue<CopierCache> COPIERS = new ClassValue<>() {
        @Override
        protected CopierCache computeValue(Class<?> type) {
            return new CopierCache();
        }
    };
    private static final ConcurrentMap<Class<?>, Constructor<?>> CONSTRUCTORS = new ConcurrentHashMap<>();
    private static final ClassValue<Map<String, MapSetter>> MAP_SETTERS = new ClassValue<>() {
        @Override
        protected Map<String, MapSetter> computeValue(Class<?> type) {
            Map<String, MapSetter> setters = new LinkedHashMap<>();
            for (Method method : type.getMethods()) {
                if (isSetter(method) && !Modifier.isStatic(method.getModifiers())) {
                    setters.putIfAbsent(propertyName(method.getName()), new MapSetter(method));
                }
            }
            return Map.copyOf(setters);
        }
    };
    private static final ClassValue<ConcurrentMap<String, MethodHandle>> KEY_READERS = new ClassValue<>() {
        @Override
        protected ConcurrentMap<String, MethodHandle> computeValue(Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };
    private static final ConcurrentMap<TypePair, Map<String, Rule>> FIELD_MAPPINGS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<ConfiguredTypePair, Copier> CONFIGURED_COPIERS = new ConcurrentHashMap<>();
    private static final AtomicLong CLASS_SEQUENCE = new AtomicLong();

    /**
     * 创建字段改名映射配置器。未配置的字段仍按同名规则匹配。
     *
     * @param sourceType 来源类型
     * @param targetType 目标类型
     * @return 字段映射配置器
     */
    public static <S, T> MappingBuilder<S, T> configure(Class<S> sourceType, Class<T> targetType) {
        return new MappingBuilder<>(sourceType, targetType);
    }

    /**
     * 将对象复制到目标类型，字段按名称和可赋值类型匹配。
     *
     * @param source 来源对象
     * @param targetType 目标类型
     * @return 新对象，source 或 targetType 为空时返回 null
     */
    public static <T> T copy(Object source, Class<T> targetType) {
        if (source == null || targetType == null) {
            return null;
        }
        if (source instanceof Map<?, ?> map) {
            return copyMapToBean(map, targetType);
        }
        @SuppressWarnings("unchecked")
        T result = (T) copier(source.getClass(), targetType).copy(source);
        return result;
    }

    /**
     * 将对象复制到目标类型，并应用本次调用的字段映射规则。
     *
     * @param source 来源对象
     * @param targetType 目标类型
     * @param mapping 本次复制使用的字段映射
     * @param <S> 来源类型
     * @param <T> 目标类型
     * @return 转换后的对象，source 或 targetType 为空时返回 null
     */
    public static <S, T> T copy(S source, Class<T> targetType, Consumer<MappingBuilder<S, T>> mapping) {
        if (source == null || targetType == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        Class<S> sourceType = (Class<S>) source.getClass();
        MappingBuilder<S, T> builder = new MappingBuilder<>(sourceType, targetType);
        mapping.accept(builder);
        return builder.copyScoped(source);
    }

    /**
     * 批量复制对象，并对本次调用的列表应用字段映射规则。
     *
     * @param source 来源列表
     * @param targetType 目标元素类型
     * @param mapping 本次复制使用的字段映射
     * @param <S> 来源元素类型
     * @param <T> 目标元素类型
     * @return 转换后的列表，source 为 null 时返回 null，空列表时返回新的空列表
     */
    public static <S, T> List<T> copyList(Collection<S> source, Class<T> targetType,
                                           Consumer<MappingBuilder<S, T>> mapping) {
        if (source == null || targetType == null) {
            return null;
        }
        if (source.isEmpty()) {
            return new ArrayList<>();
        }
        List<T> result = new ArrayList<>(source.size());
        Map<Class<?>, Copier> configuredCopiers = new HashMap<>();
        for (S item : source) {
            if (item == null) {
                result.add(null);
                continue;
            }
            @SuppressWarnings("unchecked")
            Class<S> sourceType = (Class<S>) item.getClass();
            Copier configured = configuredCopiers.computeIfAbsent(sourceType,
                type -> configuredCopier(sourceType, targetType, mapping));
            @SuppressWarnings("unchecked")
            T copy = (T) configured.copy(item);
            result.add(copy);
        }
        return result;
    }

    private static <S, T> Copier configuredCopier(Class<S> sourceType, Class<T> targetType,
                                                   Consumer<MappingBuilder<S, T>> mapping) {
        MappingBuilder<S, T> builder = new MappingBuilder<>(sourceType, targetType);
        mapping.accept(builder);
        return builder.scopedCopier();
    }

    /**
     * 将来源对象属性复制到已有目标对象。
     *
     * @param source 来源对象
     * @param target 目标对象
     * @return 填充后的目标对象，任一参数为空时返回 null
     */
    public static <T> T copy(Object source, T target) {
        if (source == null || target == null) {
            return null;
        }
        if (source instanceof Map<?, ?> map) {
            return copyMapToExistingBean(map, target);
        }
        @SuppressWarnings("unchecked")
        T result = (T) copier(source.getClass(), target.getClass()).copy(source, target);
        return result;
    }

    /**
     * 批量复制集合元素。
     *
     * @param source 来源集合
     * @param targetType 目标元素类型
     * @return 转换后的列表，来源为空时返回 null，来源为空集合时返回空列表
     */
    public static <S, T> List<T> copy(Collection<S> source, Class<T> targetType) {
        if (source == null) {
            return null;
        }
        if (CollUtil.isEmpty(source)) {
            return new ArrayList<>();
        }
        List<T> result = new ArrayList<>(source.size());
        Batch<T> batch = new Batch<>(targetType);
        for (S item : source) {
            result.add(batch.copy(item));
        }
        return result;
    }

    // 仅在当前批次内复用，相邻同类型元素无需重复查找复制器或判断 Map 类型。
    private static final class Batch<T> {
        private final Class<T> target;
        private Class<?> source;
        private Copier current;

        private Batch(Class<T> target) {
            this.target = target;
        }

        @SuppressWarnings("unchecked")
        private T copy(Object item) {
            if (item == null) {
                return null;
            }
            if (item.getClass() != source) {
                source = item.getClass();
                current = item instanceof Map<?, ?> ? null : copier(source, target);
            }
            return current == null ? copyMapToBean((Map<?, ?>) item, target) : (T) current.copy(item);
        }
    }

    /**
     * 将 Map 属性复制到目标 Bean。
     *
     * @param source 来源 Map
     * @param targetType 目标类型
     * @return 转换后的对象，Map 为空或目标类型为空时返回 null
     */
    public static <T> T copy(Map<?, ?> source, Class<T> targetType) {
        if (MapUtil.isEmpty(source) || targetType == null) {
            return null;
        }
        T target = newInstance(targetType);
        return copyMapToExistingBean(source, target);
    }

    /**
     * 将 Map 属性复制到已有目标 Bean。
     *
     * @param source 来源 Map
     * @param target 目标对象
     * @return 填充后的目标对象，任一参数为空时返回 null
     */
    public static <T> T copy(Map<?, ?> source, T target) {
        if (MapUtil.isEmpty(source) || target == null) {
            return null;
        }
        return copyMapToExistingBean(source, target);
    }

    private static <T> T copyMapToBean(Map<?, ?> source, Class<T> targetType) {
        if (MapUtil.isEmpty(source) || targetType == null) {
            return null;
        }
        return copyMapToExistingBean(source, newInstance(targetType));
    }

    private static <T> T copyMapToExistingBean(Map<?, ?> source, T target) {
        if (MapUtil.isEmpty(source) || target == null) {
            return null;
        }
        Map<String, MapSetter> setters = MAP_SETTERS.get(target.getClass());
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            String key = String.valueOf(entry.getKey());
            MapSetter setter = setters.get(key);
            if (setter == null && !key.isEmpty() && Character.isUpperCase(key.charAt(0))) {
                setter = setters.get(Character.toLowerCase(key.charAt(0)) + key.substring(1));
            }
            if (setter != null) {
                Object converted = convertMapPropertyValue(entry.getValue(), setter);
                if (converted != Unconvertible.VALUE) {
                    setter.write(target, converted);
                }
            }
        }
        return target;
    }

    /**
     * 将 List 转换为以指定属性为键的 Map。
     *
     * @param source 来源集合
     * @param keyProperty 键属性名
     * @param targetType Map 值目标类型
     * @return 转换后的 Map，来源为空时返回 null，来源中的 null 元素会跳过
     */
    public static <S, K, V> Map<K, V> copy(Collection<S> source, String keyProperty, Class<V> targetType) {
        if (keyProperty == null || keyProperty.isBlank()) {
            throw new IllegalArgumentException("Key property is required");
        }
        if (source == null) {
            return null;
        }
        Map<K, V> result = LinkedHashMap.newLinkedHashMap(source.size());
        Class<?> sourceType = null;
        Copier current = null;
        MethodHandle reader = null;
        for (S item : source) {
            if (item == null) {
                continue;
            }
            if (item.getClass() != sourceType) {
                sourceType = item.getClass();
                reader = keyReader(sourceType, keyProperty);
                current = copier(sourceType, targetType);
            }
            @SuppressWarnings("unchecked")
            K key = (K) readProperty(item, keyProperty, reader);
            result.put(key, targetType.cast(current.copy(item)));
        }
        return result;
    }

    private static MethodHandle keyReader(Class<?> sourceType, String keyProperty) {
        return KEY_READERS.get(sourceType).computeIfAbsent(keyProperty, ignored -> {
            Method keyGetter = getter(sourceType, keyProperty, Object.class);
            if (keyGetter == null) {
                throw new IllegalArgumentException("No readable property '" + keyProperty + "' on " + sourceType.getName());
            }
            return getterHandle(keyGetter);
        });
    }

    /**
     * 转换 Map 的值并保留原键。
     *
     * @param source 来源 Map
     * @param targetValueType 目标值类型
     * @return 转换后的 Map
     */
    static Map<Object, Object> copyMapValues(Map<?, ?> source, Class<?> targetValueType) {
        if (source == null) {
            return null;
        }
        Map<Object, Object> result = LinkedHashMap.newLinkedHashMap(source.size());
        Batch<?> batch = new Batch<>(targetValueType);
        source.forEach((key, value) -> result.put(key, batch.copy(value)));
        return result;
    }

    private static Copier copier(Class<?> sourceType, Class<?> targetType) {
        CopierCache cache = COPIERS.get(sourceType);
        for (Entry entry : cache.entries) {
            if (entry.target == targetType) {
                return entry.copier;
            }
        }
        return cache.resolve(sourceType, targetType);
    }

    private record Entry(Class<?> target, Copier copier) {
    }

    private static final class CopierCache {
        // 常见的少量目标直接按类型引用匹配，发布后不修改数组。
        private volatile Entry[] entries = new Entry[0];
        private final ConcurrentMap<Class<?>, Copier> targets = new ConcurrentHashMap<>();

        private Copier resolve(Class<?> source, Class<?> target) {
            Copier cached = targets.get(target);
            if (cached != null) {
                return cached;
            }
            synchronized (this) {
                Copier result = targets.computeIfAbsent(target, type -> createCopier(new TypePair(source, type)));
                refresh();
                return result;
            }
        }

        private synchronized void invalidate(Class<?> target) {
            targets.remove(target);
            refresh();
        }

        private void refresh() {
            entries = targets.entrySet().stream().limit(4)
                .map(item -> new Entry(item.getKey(), item.getValue())).toArray(Entry[]::new);
        }
    }

    private static Copier createCopier(TypePair pair) {
        return createCopier(pair, FIELD_MAPPINGS.getOrDefault(pair, Map.of()));
    }

    private static Copier createCopier(TypePair pair, Map<String, Rule> rules) {
        List<PropertyPair> properties = matchingProperties(pair.sourceType, pair.targetType, rules);
        Constructor<?> targetConstructor = constructor(pair.targetType);
        ByteCodeAppender newObjectAppender = createAppender(pair, properties, true);
        ByteCodeAppender existingObjectAppender = createAppender(pair, properties, false);
        String generatedName = CopyUtils.class.getPackageName() + ".GeneratedCopier" + CLASS_SEQUENCE.incrementAndGet();

        Class<?> generatedClass = new ByteBuddy()
            .subclass(Object.class)
            .name(generatedName)
            .implement(Copier.class)
            .defineMethod("copy", Object.class, Visibility.PUBLIC)
            .withParameter(Object.class)
            .intercept(new Implementation.Simple(newObjectAppender))
            .defineMethod("copy", Object.class, Visibility.PUBLIC)
            .withParameters(Object.class, Object.class)
            .intercept(new Implementation.Simple(existingObjectAppender))
            .make()
            .load(CopyUtils.class.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
            .getLoaded();
        try {
            Copier generated = (Copier) generatedClass.getDeclaredConstructor().newInstance();
            Rule[] custom = rules.values().stream().filter(rule -> rule.reader != null).toArray(Rule[]::new);
            return custom.length == 0 ? generated : new ConfiguredCopier(generated, custom);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot instantiate generated copier for " + pair, exception);
        }
    }

    private static ByteCodeAppender createAppender(TypePair pair, List<PropertyPair> properties, boolean createTarget) {
        return (visitor, context, method) -> {
            String targetName = Type.getInternalName(pair.targetType);
            if (createTarget) {
                visitor.visitTypeInsn(Opcodes.NEW, targetName);
                visitor.visitInsn(Opcodes.DUP);
                visitor.visitMethodInsn(Opcodes.INVOKESPECIAL, targetName, "<init>", "()V", false);
                visitor.visitVarInsn(Opcodes.ASTORE, 2);
            } else {
                visitor.visitVarInsn(Opcodes.ALOAD, 2);
                visitor.visitTypeInsn(Opcodes.CHECKCAST, targetName);
                visitor.visitVarInsn(Opcodes.ASTORE, 3);
            }

            int targetLocal = createTarget ? 2 : 3;
            for (PropertyPair property : properties) {
                visitor.visitVarInsn(Opcodes.ALOAD, targetLocal);
                visitor.visitVarInsn(Opcodes.ALOAD, 1);
                visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(pair.sourceType));
                Class<?> owner = property.getter.getDeclaringClass();
                visitor.visitMethodInsn(owner.isInterface() ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL,
                    Type.getInternalName(owner), property.getter.getName(), Type.getMethodDescriptor(property.getter), owner.isInterface());
                if (property.listElementType != null) {
                    visitor.visitLdcInsn(Type.getType(property.listElementType));
                    visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(CopyUtils.class), "copy",
                        "(Ljava/util/Collection;Ljava/lang/Class;)Ljava/util/List;", false);
                    visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(property.setter.getParameterTypes()[0]));
                } else if (property.mapValueType != null) {
                    visitor.visitLdcInsn(Type.getType(property.mapValueType));
                    visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(CopyUtils.class), "copyMapValues",
                        "(Ljava/util/Map;Ljava/lang/Class;)Ljava/util/Map;", false);
                    visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(property.setter.getParameterTypes()[0]));
                } else if (property.nestedType != null) {
                    visitor.visitLdcInsn(Type.getType(property.nestedType));
                    visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(CopyUtils.class), "copy",
                        "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false);
                    visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(property.setter.getParameterTypes()[0]));
                } else if (isDirectlyCompatible(property.getter.getReturnType(), property.setter.getParameterTypes()[0])) {
                    adaptValue(visitor, property.getter.getReturnType(), property.setter.getParameterTypes()[0]);
                } else {
                    boxValue(visitor, property.getter.getReturnType());
                    Class<?> parameter = property.setter.getParameterTypes()[0];
                    if (parameter.isPrimitive()) {
                        visitor.visitFieldInsn(Opcodes.GETSTATIC, Type.getInternalName(wrap(parameter)), "TYPE", "Ljava/lang/Class;");
                    } else {
                        visitor.visitLdcInsn(Type.getType(parameter));
                    }
                    visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(CopyUtils.class), "convertValue",
                        "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false);
                    visitor.visitInsn(Opcodes.DUP);
                    visitor.visitFieldInsn(Opcodes.GETSTATIC, Type.getInternalName(Unconvertible.class), "VALUE",
                        "L" + Type.getInternalName(Unconvertible.class) + ";");
                    Label validValue = new Label();
                    visitor.visitJumpInsn(Opcodes.IF_ACMPNE, validValue);
                    visitor.visitInsn(Opcodes.POP);
                    visitor.visitInsn(Opcodes.POP);
                    Label skipSetter = new Label();
                    visitor.visitJumpInsn(Opcodes.GOTO, skipSetter);
                    visitor.visitLabel(validValue);
                    Object[] locals = createTarget
                        ? new Object[]{context.getInstrumentedType().getInternalName(), "java/lang/Object", targetName}
                        : new Object[]{context.getInstrumentedType().getInternalName(), "java/lang/Object", "java/lang/Object", targetName};
                    visitor.visitFrame(Opcodes.F_FULL, locals.length, locals, 2,
                        new Object[]{targetName, "java/lang/Object"});
                    unboxOrCast(visitor, property.setter.getParameterTypes()[0]);
                    emitSetter(visitor, property.setter);
                    visitor.visitLabel(skipSetter);
                    visitor.visitFrame(Opcodes.F_FULL, locals.length, locals, 0, null);
                    continue;
                }
                emitSetter(visitor, property.setter);
            }
            visitor.visitVarInsn(Opcodes.ALOAD, targetLocal);
            visitor.visitInsn(Opcodes.ARETURN);
            return new ByteCodeAppender.Size(4, createTarget ? 3 : 4);
        };
    }

    private static void emitSetter(MethodVisitor visitor, Method setter) {
        Class<?> owner = setter.getDeclaringClass();
        visitor.visitMethodInsn(owner.isInterface() ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL,
            Type.getInternalName(owner), setter.getName(), Type.getMethodDescriptor(setter), owner.isInterface());
        // 链式 setter 的返回值不能留在操作数栈上。
        int size = Type.getType(setter.getReturnType()).getSize();
        if (size != 0) {
            visitor.visitInsn(size == 2 ? Opcodes.POP2 : Opcodes.POP);
        }
    }

    private static List<PropertyPair> matchingProperties(Class<?> sourceType, Class<?> targetType, Map<String, Rule> rules) {
        List<PropertyPair> pairs = new ArrayList<>();
        for (Method targetSetter : targetType.getMethods()) {
            if (!isSetter(targetSetter)) {
                continue;
            }
            String targetProperty = propertyName(targetSetter.getName());
            Rule rule = rules.get(targetProperty);
            if (rule != null && rule.reader != null) {
                continue;
            }
            String property = rule == null ? targetProperty : rule.property;
            Class<?> sourcePropertyType = propertyType(sourceType, property);
            if (sourcePropertyType != null && Map.class.isAssignableFrom(sourcePropertyType)
                && Map.class.isAssignableFrom(targetSetter.getParameterTypes()[0])) {
                Method sourceGetter = getter(sourceType, property, sourcePropertyType);
                Class<?> sourceValueType = sourceGetter == null ? null : genericMapValueType(sourceGetter.getGenericReturnType());
                Class<?> targetValueType = genericMapValueType(targetSetter.getGenericParameterTypes()[0]);
                if (sourceValueType != null && targetValueType != null
                    && !targetValueType.isAssignableFrom(sourceValueType)) {
                    pairs.add(new PropertyPair(sourceGetter, targetSetter, null, null, targetValueType));
                    continue;
                }
            }
            if (sourcePropertyType != null && List.class.isAssignableFrom(sourcePropertyType)
                && List.class.isAssignableFrom(targetSetter.getParameterTypes()[0])) {
                Class<?> targetElementType = genericElementType(targetSetter);
                Method sourceGetter = getter(sourceType, property, sourcePropertyType);
                Class<?> sourceElementType = sourceGetter == null ? null : genericListElementType(sourceGetter.getGenericReturnType());
                if (targetElementType != null && sourceElementType != null
                    && !targetElementType.isAssignableFrom(sourceElementType)) {
                    sourceGetter = getter(sourceType, property, sourcePropertyType);
                    pairs.add(new PropertyPair(sourceGetter, targetSetter, targetElementType, null, null));
                    continue;
                }
            }
            Method sourceGetter = getter(sourceType, property, targetSetter.getParameterTypes()[0]);
            if (sourceGetter != null) {
                pairs.add(new PropertyPair(sourceGetter, targetSetter, null, null, null));
                continue;
            }
            if (sourcePropertyType != null && isConvertible(sourcePropertyType, targetSetter.getParameterTypes()[0])) {
                sourceGetter = getter(sourceType, property, Object.class);
                pairs.add(new PropertyPair(sourceGetter, targetSetter, null, null, null));
                continue;
            }
            if (sourcePropertyType != null && isBeanType(sourcePropertyType)
                && isBeanType(targetSetter.getParameterTypes()[0])) {
                sourceGetter = getter(sourceType, property, sourcePropertyType);
                pairs.add(new PropertyPair(sourceGetter, targetSetter, null, targetSetter.getParameterTypes()[0], null));
            }
        }
        return pairs;
    }

    private static Method getter(Class<?> sourceType, String property, Class<?> targetType) {
        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);
        for (String prefix : List.of("get", "is")) {
            try {
                Method method = sourceType.getMethod(prefix + suffix);
                if (!Modifier.isStatic(method.getModifiers()) && method.getReturnType() != void.class && method.getParameterCount() == 0 && compatible(targetType, method.getReturnType())) {
                    return method;
                }
            } catch (NoSuchMethodException ignored) {
                // Try the next getter prefix.
            }
        }
        return null;
    }

    private static boolean isSetter(Method method) {
        return Modifier.isPublic(method.getModifiers()) && !Modifier.isStatic(method.getModifiers()) && !method.isBridge() && method.getName().startsWith("set")
            && method.getName().length() > 3 && method.getParameterCount() == 1;
    }

    private static String propertyName(String setterName) {
        return Character.toLowerCase(setterName.charAt(3)) + setterName.substring(4);
    }

    private static boolean isDirectlyCompatible(Class<?> sourceType, Class<?> targetType) {
        return (!targetType.isPrimitive() || sourceType.isPrimitive()) && compatible(targetType, sourceType);
    }

    /**
     * 将值转换为目标属性类型，无法可靠转换时返回内部哨兵并跳过该属性。
     *
     * @param value 原始值
     * @param targetType 目标属性类型
     * @return 转换结果或内部不支持标记
     */
    static Object convertValue(Object value, Class<?> targetType) {
        if (value == null) {
            return targetType.isPrimitive() ? Unconvertible.VALUE : null;
        }
        Class<?> wrappedTarget = wrap(targetType);
        if (wrappedTarget.isInstance(value)) {
            return value;
        }
        try {
            if (wrappedTarget == String.class) {
                return String.valueOf(value);
            }
            if (Number.class.isAssignableFrom(wrappedTarget)) {
                if (value instanceof Number number) {
                    if (wrappedTarget == Byte.class) {
                        return number.byteValue();
                    }
                    if (wrappedTarget == Short.class) {
                        return number.shortValue();
                    }
                    if (wrappedTarget == Integer.class) {
                        return number.intValue();
                    }
                    if (wrappedTarget == Long.class) {
                        return number.longValue();
                    }
                    if (wrappedTarget == Float.class) {
                        return number.floatValue();
                    }
                    if (wrappedTarget == Double.class) {
                        return number.doubleValue();
                    }
                }
                if (value instanceof CharSequence text) {
                    String number = text.toString().trim();
                    if (wrappedTarget == Byte.class) {
                        return Byte.valueOf(number);
                    }
                    if (wrappedTarget == Short.class) {
                        return Short.valueOf(number);
                    }
                    if (wrappedTarget == Integer.class) {
                        return Integer.valueOf(number);
                    }
                    if (wrappedTarget == Long.class) {
                        return Long.valueOf(number);
                    }
                    if (wrappedTarget == Float.class) {
                        return Float.valueOf(number);
                    }
                    if (wrappedTarget == Double.class) {
                        return Double.valueOf(number);
                    }
                }
            }
            if (wrappedTarget == Boolean.class && value instanceof CharSequence text) {
                return Boolean.valueOf(text.toString());
            }
            if (wrappedTarget == Character.class && value instanceof CharSequence text && !text.isEmpty()) {
                return text.charAt(0);
            }
            if (targetType.isEnum() && value instanceof CharSequence text) {
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object enumValue = Enum.valueOf((Class<? extends Enum>) targetType, text.toString());
                return enumValue;
            }
        } catch (IllegalArgumentException ignored) {
            return Unconvertible.VALUE;
        }
        return Unconvertible.VALUE;
    }

    private static Object convertMapPropertyValue(Object value, MapSetter setter) {
        Class<?> targetType = setter.type;
        if (value instanceof Map<?, ?> map && isBeanType(targetType)) {
            return copyMapToBean(map, targetType);
        }
        if (value instanceof List<?> values && List.class.isAssignableFrom(targetType)) {
            Class<?> elementType = genericElementType(setter.method);
            if (elementType != null && isBeanType(elementType)) {
                List<Object> convertedValues = new ArrayList<>(values.size());
                for (Object item : values) {
                    if (item instanceof Map<?, ?> itemMap) {
                        convertedValues.add(copyMapToBean(itemMap, elementType));
                    } else {
                        convertedValues.add(convertValue(item, elementType));
                    }
                }
                return convertedValues;
            }
        }
        return convertValue(value, targetType);
    }

    private static void unboxOrCast(MethodVisitor visitor, Class<?> targetType) {
        if (!targetType.isPrimitive()) {
            visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(targetType));
            return;
        }
        Class<?> wrapperType = wrap(targetType);
        visitor.visitTypeInsn(Opcodes.CHECKCAST, Type.getInternalName(wrapperType));
        visitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, Type.getInternalName(wrapperType),
            targetType.getName() + "Value", Type.getMethodDescriptor(Type.getType(targetType)), false);
    }

    private static boolean compatible(Class<?> targetType, Class<?> sourceType) {
        return targetType.isAssignableFrom(sourceType) || wrap(targetType).isAssignableFrom(wrap(sourceType));
    }

    private static boolean isConvertible(Class<?> sourceType, Class<?> targetType) {
        Class<?> wrappedTarget = wrap(targetType);
        return wrappedTarget == String.class || Number.class.isAssignableFrom(wrappedTarget)
            || wrappedTarget == Boolean.class || wrappedTarget == Character.class || targetType.isEnum();
    }

    private static Class<?> propertyType(Class<?> sourceType, String property) {
        Method method = getter(sourceType, property, Object.class);
        return method == null ? null : method.getReturnType();
    }

    private static Class<?> genericElementType(Method setter) {
        return genericListElementType(setter.getGenericParameterTypes()[setter.getParameterCount() - 1]);
    }

    private static Class<?> genericListElementType(java.lang.reflect.Type genericType) {
        if (genericType instanceof ParameterizedType parameterizedType) {
            java.lang.reflect.Type elementType = parameterizedType.getActualTypeArguments()[0];
            if (elementType instanceof Class<?> type) {
                return type;
            }
        }
        return null;
    }

    private static Class<?> genericMapValueType(java.lang.reflect.Type genericType) {
        if (genericType instanceof ParameterizedType parameterizedType) {
            java.lang.reflect.Type valueType = parameterizedType.getActualTypeArguments()[1];
            if (valueType instanceof Class<?> type) {
                return type;
            }
        }
        return null;
    }

    private static boolean isBeanType(Class<?> type) {
        return !type.isPrimitive() && !type.isArray() && !type.isEnum() && !type.isInterface()
            && !Modifier.isAbstract(type.getModifiers()) && !type.getName().startsWith("java.");
    }

    private static void adaptValue(MethodVisitor visitor, Class<?> sourceType, Class<?> targetType) {
        if (sourceType == targetType) {
            return;
        }
        Class<?> wrappedSource = wrap(sourceType);
        if (targetType.isPrimitive() && !sourceType.isPrimitive()) {
            String methodName = targetType.getName() + "Value";
            String descriptor = Type.getMethodDescriptor(Type.getType(targetType));
            visitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, Type.getInternalName(sourceType), methodName, descriptor, false);
        } else if (!targetType.isPrimitive() && sourceType.isPrimitive()) {
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(wrappedSource), "valueOf",
                "(" + Type.getDescriptor(sourceType) + ")" + Type.getDescriptor(wrappedSource), false);
        }
    }

    private static void boxValue(MethodVisitor visitor, Class<?> sourceType) {
        if (sourceType.isPrimitive()) {
            Class<?> wrapperType = wrap(sourceType);
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(wrapperType), "valueOf",
                "(" + Type.getDescriptor(sourceType) + ")" + Type.getDescriptor(wrapperType), false);
        }
    }

    private static Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        return Double.class;
    }

    private static MethodHandle getterHandle(Method getter) {
        try {
            return MethodHandles.lookup().unreflect(getter)
                .asType(MethodType.methodType(Object.class, Object.class));
        } catch (IllegalAccessException exception) {
            throw new IllegalArgumentException("Cannot access key property getter " + getter.getName(), exception);
        }
    }

    private static Object readProperty(Object source, String property, MethodHandle getter) {
        if (source == null || getter == null) {
            return null;
        }
        try {
            return (Object) getter.invokeExact(source);
        } catch (Throwable throwable) {
            throw new IllegalArgumentException("Cannot read property '" + property + "'", throwable);
        }
    }

    private static <T> T newInstance(Class<T> type) {
        try {
            @SuppressWarnings("unchecked")
            Constructor<T> targetConstructor = (Constructor<T>) CONSTRUCTORS.computeIfAbsent(type, CopyUtils::findConstructor);
            return targetConstructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Cannot instantiate target type " + type.getName(), exception);
        }
    }

    private static Constructor<?> constructor(Class<?> type) {
        return CONSTRUCTORS.computeIfAbsent(type, CopyUtils::findConstructor);
    }

    private static Constructor<?> findConstructor(Class<?> type) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Target type needs a no-argument constructor: " + type.getName(), exception);
        }
    }

    private static final class MapSetter {
        private final Method method;
        private final Class<?> type;
        private final MethodHandle writer;

        private MapSetter(Method method) {
            this.method = method;
            this.type = method.getParameterTypes()[0];
            try {
                writer = MethodHandles.lookup().unreflect(method)
                    .asType(MethodType.methodType(void.class, Object.class, Object.class));
            } catch (IllegalAccessException exception) {
                throw new IllegalArgumentException("Cannot access setter " + method, exception);
            }
        }

        private void write(Object target, Object value) {
            try {
                writer.invokeExact(target, value);
            } catch (Throwable throwable) {
                throw new IllegalArgumentException("Cannot set property " + method.getName(), throwable);
            }
        }
    }
    private record TypePair(Class<?> sourceType, Class<?> targetType) {
    }

    private record ConfiguredTypePair(TypePair pair, List<MappingSignature> mappings) {
    }

    private record MappingSignature(String sourceProperty, String targetProperty, Function<?, ?> converter) {
    }

    private record PropertyPair(Method getter, Method setter, Class<?> listElementType,
                                Class<?> nestedType, Class<?> mapValueType) {
    }

    private enum Unconvertible {
        VALUE
    }

    private record Rule(String property, Function<Object, ?> reader, MapSetter setter) {
    }

    private record ConfiguredCopier(Copier generated, Rule[] rules) implements Copier {
        @Override
        public Object copy(Object source) {
            return apply(source, generated.copy(source));
        }

        @Override
        public Object copy(Object source, Object target) {
            return apply(source, generated.copy(source, target));
        }

        private Object apply(Object source, Object target) {
            for (Rule rule : rules) {
                Object value = rule.reader.apply(source);
                Object converted = convertValue(value, rule.setter.type);
                if (converted == Unconvertible.VALUE) {
                    if (value == null) {
                        continue;
                    }
                    throw new IllegalArgumentException("Cannot map " + rule.property + " to " + rule.setter.method);
                }
                rule.setter.write(target, converted);
            }
            return target;
        }
    }

    interface Copier {
        Object copy(Object source);

        Object copy(Object source, Object target);
    }

    /**
     * 字段改名映射配置器。
     *
     * @param <S> 来源类型
     * @param <T> 目标类型
     */
    public static final class MappingBuilder<S, T> {
        private final TypePair pair;
        private final Map<String, Rule> mappings = new LinkedHashMap<>();
        private final Map<String, MappingSignature> signatures = new LinkedHashMap<>();

        private MappingBuilder(Class<S> sourceType, Class<T> targetType) {
            this.pair = new TypePair(sourceType, targetType);
        }

        /**
         * 将来源属性映射到目标属性。
         *
         * @param sourceProperty 来源属性名，支持以点分隔的多级 Bean 属性
         * @param targetProperty 目标属性名
         * @return 当前配置器
         */
        public MappingBuilder<S, T> map(String sourceProperty, String targetProperty) {
            return bind(sourceProperty, targetProperty, null);
        }

        /**
         * 读取来源属性后使用自定义函数转换。路径中遇到 null 时跳过函数，
         * 引用类型写入 null，基本类型保留原值。
         *
         * @param sourceProperty 来源属性路径
         * @param targetProperty 目标属性名
         * @param converter 字段转换函数
         * @param <V> 来源属性值类型
         * @return 当前配置器
         */
        public <V> MappingBuilder<S, T> map(String sourceProperty, String targetProperty, Function<V, ?> converter) {
            return bind(sourceProperty, targetProperty, java.util.Objects.requireNonNull(converter));
        }

        @SuppressWarnings("unchecked")
        private <V> MappingBuilder<S, T> bind(String path, String target, Function<V, ?> converter) {
            MapSetter setter = MAP_SETTERS.get(pair.targetType).get(target);
            if (setter == null) {
                throw new IllegalArgumentException("Unknown target property: " + target);
            }
            String[] names = path.split("\\.", -1);
            MethodHandle[] getters = new MethodHandle[names.length];
            Class<?> type = pair.sourceType;
            for (int i = 0; i < names.length; i++) {
                Method method = names[i].isBlank() ? null : getter(type, names[i], Object.class);
                if (method == null || Modifier.isStatic(method.getModifiers()) || method.getReturnType() == void.class) {
                    throw new IllegalArgumentException("Invalid source path: " + path);
                }
                getters[i] = getterHandle(method);
                type = method.getReturnType();
            }
            Function<Object, ?> reader = null;
            if (names.length > 1 || converter != null) {
                reader = source -> {
                    Object value = source;
                    for (MethodHandle handle : getters) {
                        if (value == null) {
                            return null;
                        }
                        value = readProperty(value, path, handle);
                    }
                    return value == null || converter == null ? value : converter.apply((V) value);
                };
            }
            mappings.put(target, new Rule(path, reader, setter));
            signatures.put(target, new MappingSignature(path, target, converter));
            return this;
        }

        /**
         * 注册配置并使后续转换使用更新后的转换器。
         */
        public void register() {
            FIELD_MAPPINGS.put(pair, Map.copyOf(mappings));
            COPIERS.get(pair.sourceType).invalidate(pair.targetType);
        }

        @SuppressWarnings("unchecked")
        private T copyScoped(S source) {
            if (source == null) {
                return null;
            }
            return (T) scopedCopier().copy(source);
        }

        private Copier scopedCopier() {
            List<MappingSignature> mappingNames = List.copyOf(signatures.values());
            ConfiguredTypePair key = new ConfiguredTypePair(pair, mappingNames);
            return CONFIGURED_COPIERS.computeIfAbsent(key, ignored -> createCopier(pair, Map.copyOf(mappings)));
        }
    }

}
