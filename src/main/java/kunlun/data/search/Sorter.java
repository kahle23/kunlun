/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search;

import kunlun.data.search.model.SortField;

import java.util.List;
import java.util.Map;

/**
 * 排序器：把调用方传入的排序参数（{@link kunlun.data.search.model.SortField} 列表）
 * 应用到排序目标对象上.<br />
 * <p>存储无关的契约，实现由使用方提供、经 SPI（META-INF/services）注册；排序目标不限于数据库查询.
 * <p>实现约定：字段名必须按白名单解析（如实体元数据），不得直接拼接外部传入的列名；
 * 排序项顺序即排序优先级；单项解析失败只跳过该项并告警，不中断其余项；未传排序参数时无操作.
 *
 * @author Kahle
 */
public interface Sorter {

    /**
     * 是否支持该排序目标对象（按类型路由）.
     *
     * @param target 排序目标对象
     * @return 支持返回 true
     */
    boolean supports(Object target);

    /**
     * 应用自定义排序.
     *
     * @param target 排序目标对象
     * @param entityClass 排序字段名所归属的类型（字段名解析的元数据来源）
     * @param sortFields 调用方传入的排序参数（可为空，为空时无操作）
     * @param options 通用扩展选项（可为 null），key 的语义由各实现与调用方自行约定
     * @return 有任意一项排序实际生效返回 true
     */
    boolean applySort(Object target, Class<?> entityClass, List<SortField> sortFields, Map<String, Object> options);

}
