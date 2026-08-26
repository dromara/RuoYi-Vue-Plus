package org.dromara.gis.service.support;

import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.MethodFilter;
import org.springframework.expression.PropertyAccessor;
import org.springframework.expression.TypedValue;
import org.springframework.expression.spel.SpelMessage;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.ReflectiveMethodResolver;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 指标值SpEL换算服务，仅支持单值表达式，变量名为value。
 *
 * @author Liu Hao
 */
@Service
public class GisMetricValueConvertService {

    /** 允许调用的实例方法名白名单，仅限数值/字符串常用方法。 */
    private static final Set<String> SAFE_METHOD_NAMES = Set.of(
        "abs", "add", "charAt", "compareTo", "concat", "contains", "divide", "doubleValue",
        "endsWith", "floatValue", "intValue", "isEmpty", "isBlank", "length", "longValue",
        "max", "min", "movePointLeft", "movePointRight", "multiply", "negate", "pow",
        "replace", "setScale", "startsWith", "strip", "stripLeading", "stripTrailing",
        "stripTrailingZeros", "substring", "subtract", "toLowerCase", "toPlainString",
        "toUpperCase", "trim");

    private final SpelExpressionParser parser = new SpelExpressionParser();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    /**
     * 按表达式换算原始指标值。
     *
     * @param rawValue   原始指标值
     * @param expression SpEL表达式，变量value为原始值
     * @return 换算后的字符串
     */
    public String convert(String rawValue, String expression) {
        if (rawValue == null || expression == null || expression.isBlank()) {
            return rawValue;
        }
        Object result;
        try {
            result = expressionCache.computeIfAbsent(expression, parser::parseExpression)
                .getValue(restrictedContext(rawValue));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("指标换算表达式执行失败：" + expression + "，" + ex.getMessage(), ex);
        }
        if (result == null) {
            return rawValue;
        }
        if (result instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (result instanceof Number number) {
            return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(result);
    }

    /**
     * 校验表达式是否可解析并可用样例值求值。
     *
     * @param expression SpEL表达式
     */
    public void validate(String expression) {
        if (expression == null || expression.isBlank()) {
            return;
        }
        try {
            expressionCache.computeIfAbsent(expression, parser::parseExpression)
                .getValue(restrictedContext("1"));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("指标换算表达式不合法：" + expression + "，" + ex.getMessage(), ex);
        }
    }

    private StandardEvaluationContext restrictedContext(String rawValue) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setRootObject(toNumeric(rawValue));
        context.setPropertyAccessors(List.of(new ValuePropertyAccessor()));
        context.setVariable("round", function("round", Object.class, int.class));
        context.setVariable("abs", function("abs", Object.class));
        context.setVariable("floor", function("floor", Object.class));
        context.setVariable("ceil", function("ceil", Object.class));
        context.setTypeLocator(typeName -> {
            throw new org.springframework.expression.spel.SpelEvaluationException(SpelMessage.TYPE_NOT_FOUND, typeName);
        });
        context.setConstructorResolvers(List.of((ctx, name, arguments) -> null));
        ReflectiveMethodResolver methodResolver = new ReflectiveMethodResolver();
        methodResolver.registerMethodFilter(BigDecimal.class, restrictedMethodFilter());
        methodResolver.registerMethodFilter(String.class, restrictedMethodFilter());
        context.setMethodResolvers(List.of(methodResolver));
        return context;
    }

    /**
     * 只读属性访问器，把根对象的值暴露为value属性。
     */
    static final class ValuePropertyAccessor implements PropertyAccessor {

        @Override
        public Class<?>[] getSpecificTargetClasses() {
            return null;
        }

        @Override
        public boolean canRead(EvaluationContext context, Object target, String name) {
            return "value".equals(name);
        }

        @Override
        public TypedValue read(EvaluationContext context, Object target, String name) {
            return new TypedValue(target);
        }

        @Override
        public boolean canWrite(EvaluationContext context, Object target, String name) {
            return false;
        }

        @Override
        public void write(EvaluationContext context, Object target, String name, Object newValue) {
            throw new UnsupportedOperationException("换算表达式不支持写操作");
        }
    }

    private MethodFilter restrictedMethodFilter() {
        return methods -> {
            List<Method> allowed = new ArrayList<>();
            for (Method method : methods) {
                boolean toStringOnlyOnObject = method.getDeclaringClass() == Object.class
                    ? "toString".equals(method.getName()) : true;
                if (SAFE_METHOD_NAMES.contains(method.getName()) && toStringOnlyOnObject) {
                    allowed.add(method);
                }
            }
            return allowed;
        };
    }

    private Method function(String name, Class<?>... parameterTypes) {
        try {
            return GisMetricValueFunctions.class.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException("换算内置函数注册失败：" + name, ex);
        }
    }

    private Object toNumeric(String rawValue) {
        try {
            return new BigDecimal(rawValue.trim());
        } catch (NumberFormatException ex) {
            return rawValue;
        }
    }

    /**
     * SpEL内置安全函数。
     */
    static final class GisMetricValueFunctions {

        private GisMetricValueFunctions() {
        }

        /** 四舍五入到指定小数位。 */
        public static Object round(Object value, int scale) {
            return toDecimal(value).setScale(scale, RoundingMode.HALF_UP);
        }

        /** 绝对值。 */
        public static Object abs(Object value) {
            return toDecimal(value).abs();
        }

        /** 向下取整。 */
        public static Object floor(Object value) {
            return toDecimal(value).setScale(0, RoundingMode.FLOOR);
        }

        /** 向上取整。 */
        public static Object ceil(Object value) {
            return toDecimal(value).setScale(0, RoundingMode.CEILING);
        }

        private static BigDecimal toDecimal(Object value) {
            if (value instanceof BigDecimal decimal) {
                return decimal;
            }
            if (value instanceof Number number) {
                return new BigDecimal(number.toString());
            }
            return new BigDecimal(String.valueOf(value));
        }
    }
}
