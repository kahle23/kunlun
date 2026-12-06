/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search.model;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * 统一的查询条件项（存储无关）：一个字段 + 一个匹配类型 + 相应值槽位，
 * 由 {@code Querier} 的实现解析成查询条件.<br />
 * <p>边界语义由查询器实现落地，本类只承载值：日粒度裸值（严格 {@code yyyy-MM-dd} 字符串、
 * 纯日期类型）统一按「含当日全天」解释——BETWEEN/LE/GT/EQ 单值改写为半开区间
 * （如 {@code >= 当日 AND < 次日}），GE/LT/NE 不改写；显式带时间的值是精确边界，一律按字面比较.
 *
 * @author Kahle
 */
public class QueryCondition implements Serializable {

    /**
     * 构建单值条件（EQ/NE/GT/GE/LT/LE/LIKE 系列通用）.
     *
     * @param field 实体属性名（驼峰）
     * @param matchType 匹配类型（见 {@link MatchType}）
     * @param value 单值
     * @return 条件项
     */
    public static QueryCondition of(String field, String matchType, Object value) {
        QueryCondition condition = new QueryCondition();
        condition.setField(field);
        condition.setMatchType(matchType);
        condition.setValue(value);
        return condition;
    }

    /**
     * 构建区间条件（BETWEEN，任一端为 null 时退化为单边比较）.
     *
     * @param field 实体属性名（驼峰）
     * @param start 区间开始（可为 null）
     * @param end 区间结束（可为 null）
     * @return 条件项
     */
    public static QueryCondition ofRange(String field, Object start, Object end) {
        QueryCondition condition = new QueryCondition();
        condition.setField(field);
        condition.setMatchType(MatchType.BETWEEN.name());
        condition.setStart(start);
        condition.setEnd(end);
        return condition;
    }

    /**
     * 构建集合条件（IN/NOT_IN 通用）.
     *
     * @param field 实体属性名（驼峰）
     * @param matchType 匹配类型（IN 或 NOT_IN）
     * @param values 集合值
     * @return 条件项
     */
    public static QueryCondition ofIn(String field, String matchType, Collection<?> values) {
        QueryCondition condition = new QueryCondition();
        condition.setField(field);
        condition.setMatchType(matchType);
        condition.setValues(values == null ? null : Arrays.asList(values.toArray()));
        return condition;
    }

    /**
     * 实体属性名（驼峰）
     */
    private String field;
    /**
     * 匹配类型，见 {@link MatchType}
     */
    private String matchType;
    /**
     * 单值：EQ/NE/GT/GE/LT/LE/LIKE 系列使用（null 或空白字符串时跳过该项）.
     */
    private Object value;
    /**
     * 集合值：IN/NOT_IN 使用（null 或空集合时跳过该项）.
     */
    private List<Object> values;
    /**
     * 区间开始：BETWEEN 使用（仅传本端时为 GE）；日粒度裸值按含当日全天解释（见类注释）.
     */
    private Object start;
    /**
     * 区间结束：BETWEEN 使用（仅传本端时为 LE）；日粒度裸值上界不含次日（见类注释）.
     */
    private Object end;

    public String getField() {

        return field;
    }

    public void setField(String field) {

        this.field = field;
    }

    public String getMatchType() {

        return matchType;
    }

    public void setMatchType(String matchType) {

        this.matchType = matchType;
    }

    public Object getValue() {

        return value;
    }

    public void setValue(Object value) {

        this.value = value;
    }

    public List<Object> getValues() {

        return values;
    }

    public void setValues(List<Object> values) {

        this.values = values;
    }

    public Object getStart() {

        return start;
    }

    public void setStart(Object start) {

        this.start = start;
    }

    public Object getEnd() {

        return end;
    }

    public void setEnd(Object end) {

        this.end = end;
    }
}
