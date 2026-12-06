/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.support;

import kunlun.core.annotation.Kv;
import kunlun.data.definition.model.FieldDefinition;
import kunlun.data.definition.model.FieldTypes;
import kunlun.data.definition.FieldResolver;
import kunlun.data.definition.annotation.FieldMeta;
import kunlun.data.definition.model.ExtrasKeys;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static kunlun.util.Assert.notNull;

/**
 * 默认字段定义器：从 {@link kunlun.data.definition.annotation.FieldMeta} 标注导出字段定义.<br />
 * <p>导出规则：只导出标注字段；预设字段（按字段名命中）优先于注解、同名整体覆盖，
 * 未标注的字段也可由预设补齐；顺序按字段声明序，子类在前、父类在后.
 * <p>导出缓存与预设字段均为类级共享，与实例无关.
 *
 * @author Kahle
 */
public class AnnotationFieldResolver implements FieldResolver {
    /**
     * 字段定义按结果类的进程内缓存
     */
    private static final ConcurrentMap<Class<?>, List<FieldDefinition>> CACHE = new ConcurrentHashMap<Class<?>, List<FieldDefinition>>();
    /**
     * 预设字段定义（key 为字段名）
     */
    private static final ConcurrentMap<String, FieldDefinition> PRESET_FIELDS = new ConcurrentHashMap<String, FieldDefinition>();

    public void registerPresetFields(FieldDefinition... fields) {
        notNull(fields, "Parameter \"fields\" must not null. ");
        for (FieldDefinition field : fields) { PRESET_FIELDS.put(field.getName(), field); }
        // 清空缓存，保证后注册的预设立即生效
        CACHE.clear();
    }

    public void unregisterPresetFields(String... names) {
        notNull(names, "Parameter \"names\" must not null. ");
        for (String name : names) { PRESET_FIELDS.remove(name); }
        CACHE.clear();
    }

    /**
     * 导出结果类的字段定义（按类进程内缓存）.<br />
     *
     * @param clazz 结果类
     * @return 字段定义列表（只读；无定义字段时为空列表）
     */
    @Override
    public List<FieldDefinition> resolve(Class<?> clazz) {
        notNull(clazz, "Parameter \"clazz\" must not null. ");
        List<FieldDefinition> columns = CACHE.get(clazz);
        if (columns != null) { return columns; }
        columns = doResolve(clazz);
        // 并发下以先入者为准：两次导出结果等价，取任一皆可
        List<FieldDefinition> prev = CACHE.putIfAbsent(clazz, columns);
        return prev != null ? prev : columns;
    }

    private static List<FieldDefinition> doResolve(Class<?> resultClass) {
        List<FieldDefinition> columns = new ArrayList<FieldDefinition>();
        for (Class<?> clazz = resultClass; clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) { continue; }
                FieldDefinition preset = PRESET_FIELDS.get(field.getName());
                if (preset != null) { columns.add(preset); continue; }
                FieldMeta meta = field.getAnnotation(FieldMeta.class);
                if (meta != null) {
                    columns.add(convert(field.getName(), field.getType(), meta));
                }
            }
        }
        return Collections.unmodifiableList(columns);
    }

    /**
     * 将字段注解转换为字段定义.<br />
     * 字段类型由 Java 字段类型经 {@link kunlun.data.definition.model.FieldTypes} 推导.
     *
     * @param name 字段名
     * @param javaType Java 字段类型
     * @param meta 字段注解
     * @return 字段定义
     */
    private static FieldDefinition convert(String name, Class<?> javaType, FieldMeta meta) {
        FieldDefinition item = FieldDefinition.of(name, meta.displayName(), meta.description());
        item.setType(FieldTypes.getType(javaType));
        item.setExtras(convertExtras(meta.extras()));
        item.setExtra(meta.extra());
        item.setSort(meta.sort());
        return item;
    }

    /**
     * 将注解 kv 数组转换为 extras 映射：登记的布尔键收敛为 Boolean（登记表见
     * {@link kunlun.data.definition.model.ExtrasKeys}），其余键透传；空 k 跳过.<br />
     *
     * @param extras 注解 kv 数组
     * @return extras 映射（保持声明序；无有效声明时为 null）
     */
    private static Map<String, Object> convertExtras(Kv[] extras) {
        if (extras == null || extras.length == 0) { return null; }
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        for (Kv kv : extras) {
            if (kv.k() == null || kv.k().isEmpty()) { continue; }
            map.put(kv.k(), ExtrasKeys.isBooleanKey(kv.k()) ? Boolean.valueOf(kv.v()) : kv.v());
        }
        return map.isEmpty() ? null : map;
    }

}
