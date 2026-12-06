/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition;

import kunlun.data.definition.model.FieldDefinition;

import java.util.Collection;

/**
 * 字段定义器：从类型解析出字段定义集合，来源不限（注解、字典、配置皆可）.<br />
 *
 * @author Kahle
 */
public interface FieldResolver {

    /**
     * 注册预设字段定义：按字段名全局生效，解析时预设优先于常规来源（同名整体覆盖），
     * 未被常规来源覆盖的字段也可由预设补齐导出.<br />
     * 注意：按字段名全局命中，跨类型同名不同义的字段慎用.
     *
     * @param fields 预设的字段定义
     */
    void registerPresetFields(FieldDefinition... fields);

    /**
     * 按字段名注销预设字段定义.<br />
     *
     * @param names 字段名
     */
    void unregisterPresetFields(String... names);

    /**
     * 解析结果类型的字段定义.<br />
     *
     * @param clazz 结果类型
     * @return 字段定义集合（无定义字段时为空集合）
     */
    Collection<FieldDefinition> resolve(Class<?> clazz);

}
