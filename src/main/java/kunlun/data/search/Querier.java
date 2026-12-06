/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search;

import kunlun.data.search.model.QueryCondition;

import java.util.List;
import java.util.Map;

/**
 * 查询器：把调用方传入的查询条件参数（{@link kunlun.data.search.model.QueryCondition} 列表）
 * 应用到查询目标对象上.<br />
 * <p>存储无关的契约，实现由使用方提供、经 SPI（META-INF/services）注册；查询目标不限于数据库查询.
 * <p>实现约定：字段名必须按白名单解析（如实体元数据），不得直接拼接外部传入的列名；
 * 条件按列表顺序逐项追加、彼此 AND 连接（OR/嵌套分组由调用方自行构建）；单项解析失败
 * （不在白名单、匹配类型未识别）或值为空（单值 null/空白、集合空、区间两端皆空）只跳过该项并告警，
 * 不中断其余项；未传条件参数时无操作.
 *
 * @author Kahle
 */
public interface Querier {

    /**
     * 是否支持该查询目标对象（按类型路由）.
     *
     * @param target 查询目标对象
     * @return 支持返回 true
     */
    boolean supports(Object target);

    /**
     * 应用查询条件.
     *
     * @param target 查询目标对象
     * @param entityClass 条件字段名所归属的类型（字段名解析的元数据来源）
     * @param conditions 调用方传入的条件参数（可为空，为空时无操作）
     * @param options 通用扩展选项（可为 null），key 的语义由各实现与调用方自行约定
     * @return 有任意一项条件实际生效返回 true
     */
    boolean applyConditions(Object target, Class<?> entityClass, List<QueryCondition> conditions, Map<String, Object> options);

}
