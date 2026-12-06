/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition;

import kunlun.data.definition.model.FieldDefinition;
import kunlun.data.definition.support.AnnotationFieldResolver;
import kunlun.util.Assert;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static kunlun.util.Assert.notNull;

/**
 * 字段词汇表门面：管理字段定义器的注册与解析，回答"一个类型有哪些字段、各自如何展示".<br />
 * <p>路由规则：按目标类型注册，解析时从结果类沿父类链向上就近命中；链上无命中时走
 * {@code Object.class} 全局默认，未注册时懒加载内置
 * {@link kunlun.data.definition.support.AnnotationFieldResolver}.
 *
 * @author Kahle
 */
public final class FieldUtil {
    private static final ConcurrentMap<Class<?>, FieldResolver> FIELD_RESOLVER_MAP = new ConcurrentHashMap<Class<?>, FieldResolver>();


    // region ======== FieldResolver 的注册、注销和访问 ========

    /**
     * 注册字段定义器（同类型重复注册时替换旧实现）.<br />
     * <p>解析时从结果类沿父类链向上就近命中已注册的定义器，故注册在父类型上对其子类一并生效.
     *
     * @param targetClass 目标类型（结果类或其任意父类型；Object.class 为全局默认）
     * @param resolver 字段定义器
     * @return 被替换的旧实现（该类型此前未注册时为 null）
     */
    public static FieldResolver registerFieldResolver(Class<?> targetClass, FieldResolver resolver) {
        notNull(targetClass, "Parameter \"targetClass\" must not null. ");
        notNull(resolver, "Parameter \"resolver\" must not null. ");
        return FIELD_RESOLVER_MAP.put(targetClass, resolver);
    }

    /**
     * 注销字段定义器（按目标类型移除）.<br />
     * <p>Object.class 为全局默认，不允许注销，只能通过
     * {@link #registerFieldResolver(Class, FieldResolver)} 覆盖.
     *
     * @param targetClass 目标类型（不允许 Object.class）
     */
    public static void unregisterFieldResolver(Class<?> targetClass) {
        notNull(targetClass, "Parameter \"targetClass\" must not null. ");
        Assert.isFalse(Object.class.equals(targetClass), "The \"targetClass\" must not Object.class. ");
        FIELD_RESOLVER_MAP.remove(targetClass);
    }

    /**
     * 取指定类型注册的字段定义器（注册表直查，不走父类链）.<br />
     *
     * @param targetClass 目标类型
     * @return 该类型的字段定义器（Object.class 未注册时懒加载内置实现，其余类型未注册时为 null）
     */
    public static FieldResolver getFieldResolver(Class<?> targetClass) {
        notNull(targetClass, "Parameter \"targetClass\" must not null. ");
        FieldResolver resolver = FIELD_RESOLVER_MAP.get(targetClass);
        if (resolver != null) { return resolver; }
        if (!Object.class.equals(targetClass)) { return null; }
        // 双重检查缓存：进锁后再取一次，仍无则写入并返回
        synchronized (FieldUtil.class) {
            FieldResolver prev = FIELD_RESOLVER_MAP.get(Object.class);
            if (prev != null) { return prev; }
            FieldResolver created = new AnnotationFieldResolver();
            FIELD_RESOLVER_MAP.put(Object.class, created);
            return created;
        }
    }

    // endregion


    // region ======== 字段导出（路由 + 委托） ========

    /**
     * 解析结果类的字段定义（沿父类链就近路由到字段定义器后委托执行）.<br />
     *
     * @param resultClass 结果类
     * @return 字段定义集合（无定义字段时为空集合）
     */
    public static Collection<FieldDefinition> resolveFields(Class<?> resultClass) {
        notNull(resultClass, "Parameter \"resultClass\" must not null. ");
        for (Class<?> clazz = resultClass; clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            FieldResolver resolver = FIELD_RESOLVER_MAP.get(clazz);
            if (resolver != null) { return resolver.resolve(resultClass); }
        }
        // 链上无特定命中：走 Object.class 全局默认（未注册时懒加载内置注解实现）
        return notNull(getFieldResolver(Object.class)).resolve(resultClass);
    }

    // endregion


    // region ======== 私有的构造方法 ========

    private FieldUtil() {

        throw new UnsupportedOperationException("Don't allow instantiation. ");
    }

    // endregion

}
