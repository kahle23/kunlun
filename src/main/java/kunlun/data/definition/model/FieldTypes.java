/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.model;

import kunlun.util.Assert;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static kunlun.util.Assert.notNull;

/**
 * 字段类型标准词表：{@link FieldDefinition#getType()} 的标准取值，描述字段的语义数据种类.<br />
 * <p>开放字符串而非枚举，消费方可自定义取值；消费端对未识别的值必须回退默认、不得报错.
 * <p>同时是"Java 类型 → 字段类型"的推导器：内置常用类型的映射，可经
 * {@link #register(String, Class...)} 注册自有类型的映射.
 *
 * @author Kahle
 */
public final class FieldTypes {

    // region ======== 标准词表（常量） ========

    /**
     * 文本（字符串/字符/枚举编码等）
     */
    public static final String TEXT = "text";
    /**
     * 整数（int/long 不分位宽）
     */
    public static final String INTEGER = "integer";
    /**
     * 小数（金额/重量等带精度数值）
     */
    public static final String DECIMAL = "decimal";
    /**
     * 布尔
     */
    public static final String BOOLEAN = "boolean";
    /**
     * 日期时间（含纯日期；是否带时分属展示约定，由消费端格式化决定）
     */
    public static final String DATETIME = "datetime";

    // endregion


    // region ======== Java 类型映射注册表（内置 + 可扩展） ========

    /**
     * Java 类型名（Class.getName()）到字段类型标准值的映射.<br />
     * java.time / java.sql 等以类名字符串登记，避免源码直接引用高版本 JDK 或可选模块的类.
     */
    private static final Map<String, String> JAVA_TYPE_MAPPING = new ConcurrentHashMap<String, String>();

    /**
     * 内置映射的类型名集合（不可注销，可经 {@link #register(String, Class...)} 同键覆盖）
     */
    private static final Set<String> BUILTIN_KEYS = new HashSet<String>();

    static {
        registerBuiltin(TEXT, String.class, Character.class, "char");
        registerBuiltin(INTEGER, Integer.class, Long.class, Short.class, Byte.class, BigInteger.class,
                "int", "long", "short", "byte");
        registerBuiltin(DECIMAL, BigDecimal.class, Double.class, Float.class, "double", "float");
        registerBuiltin(BOOLEAN, Boolean.class, "boolean");
        registerBuiltin(DATETIME, Date.class, "java.time.LocalDate", "java.time.LocalDateTime",
                "java.time.ZonedDateTime", "java.time.OffsetDateTime", "java.time.Instant",
                "java.sql.Date", "java.sql.Timestamp");
    }

    /**
     * 登记内置映射（类引用取 getName()，字符串按类名原样登记）.<br />
     * 不能与公开的 {@link #register(String, Class...)} 同名：两者可变参数擦除后签名相同。
     */
    private static void registerBuiltin(String fieldType, Object... javaTypes) {
        for (Object javaType : javaTypes) {
            String name = javaType instanceof Class ? ((Class<?>) javaType).getName() : String.valueOf(javaType);
            JAVA_TYPE_MAPPING.put(name, fieldType);
            BUILTIN_KEYS.add(name);
        }
    }

    /**
     * 注册 Java 类型到字段类型的映射（同键覆盖，注册立即生效；建议在应用启动早期调用）.<br />
     *
     * @param fieldType 字段类型标准值或自定义取值
     * @param javaTypes Java 类型
     */
    public static void register(String fieldType, Class<?>... javaTypes) {
        notNull(fieldType, "Parameter \"fieldType\" must not null. ");
        notNull(javaTypes, "Parameter \"javaTypes\" must not null. ");
        for (Class<?> javaType : javaTypes) {
            notNull(javaType, "Parameter \"javaTypes\" must not contain null. ");
            JAVA_TYPE_MAPPING.put(javaType.getName(), fieldType);
        }
    }

    /**
     * 取消注册 Java 类型到字段类型的映射（仅移除经 {@link #register(String, Class...)}
     * 注册的映射；未注册的类型静默跳过）.<br />
     * <p>内置映射不可注销（传内置类型抛出 IllegalArgumentException），要改内置映射请用
     * {@link #register(String, Class...)} 同键覆盖.
     *
     * @param javaTypes Java 类型
     */
    public static void unregister(Class<?>... javaTypes) {
        notNull(javaTypes, "Parameter \"javaTypes\" must not null. ");
        // 先整批校验再移除：可变参数中途撞内置映射时不产生部分移除的中间态
        for (Class<?> javaType : javaTypes) {
            notNull(javaType, "Parameter \"javaTypes\" must not contain null. ");
            Assert.isFalse(BUILTIN_KEYS.contains(javaType.getName()),
                    "The builtin mapping for \"" + javaType.getName() + "\" cannot be unregistered. ");
        }
        for (Class<?> javaType : javaTypes) {
            JAVA_TYPE_MAPPING.remove(javaType.getName());
        }
    }

    // endregion


    // region ======== 类型推导 ========

    /**
     * 获取 Java 字段类型对应的字段类型标准值（已注册映射优先；枚举类型默认按文本）.<br />
     *
     * @param javaType Java 字段类型（可 null）
     * @return 字段类型标准值（未识别时为 null，消费端走兜底）
     */
    public static String getType(Class<?> javaType) {
        if (javaType == null) {
            return null;
        }
        String mapped = JAVA_TYPE_MAPPING.get(javaType.getName());
        if (mapped != null) {
            return mapped;
        }
        return javaType.isEnum() ? TEXT : null;
    }

    // endregion


    // region ======== 私有的构造方法 ========

    private FieldTypes() {

        throw new UnsupportedOperationException("Don't allow instantiation. ");
    }

    // endregion

}
