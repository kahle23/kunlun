/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search.model;

import java.util.HashMap;
import java.util.Map;

/**
 * 查询条件的匹配类型（配合 {@link QueryCondition#setMatchType(String)} 传入字符串，
 * 经 {@link #of(String)} 宽松解析得到本枚举）.<br />
 * <p>{@link #IS_NULL} / {@link #NOT_NULL} / {@link #NOT_EMPTY} 为无值型，忽略值槽位；
 * 日粒度裸值的边界语义见 {@link QueryCondition} 类注释.
 *
 * @author Kahle
 */
public enum MatchType {

    /**
     * 等值（=）.
     */
    EQ,
    /**
     * 不等（&lt;&gt;）.
     */
    NE,
    /**
     * 大于（&gt;）.
     */
    GT,
    /**
     * 大于等于（&gt;=）.
     */
    GE,
    /**
     * 小于（&lt;）.
     */
    LT,
    /**
     * 小于等于（&lt;=）.
     */
    LE,
    /**
     * 模糊包含（%值%）.
     */
    LIKE,
    /**
     * 模糊不包含（NOT LIKE %值%）.
     */
    NOT_LIKE,
    /**
     * 前缀匹配（值%）.
     */
    LIKE_START,
    /**
     * 后缀匹配（%值）.
     */
    LIKE_END,
    /**
     * 集合命中（IN）.
     */
    IN,
    /**
     * 集合不命中（NOT IN）.
     */
    NOT_IN,
    /**
     * 区间（BETWEEN；仅一端时退化为 GE/LE）.
     */
    BETWEEN,
    /**
     * 为空（IS NULL）.
     */
    IS_NULL,
    /**
     * 不为空（IS NOT NULL）.
     */
    NOT_NULL,
    /**
     * 非空（IS NOT NULL；字符串列再 &lt;&gt; ''，非字符串列或取不到属性类型时只判 IS NOT NULL）.
     */
    NOT_EMPTY,
    ;

    /**
     * 宽松别名表（归一化后的输入 → 枚举）.
     */
    private static final Map<String, MatchType> ALIASES = new HashMap<String, MatchType>();

    static {
        for (MatchType type : values()) {
            ALIASES.put(normalize(type.name()), type);
        }
        // 常用别名（含业务口径的 range）
        ALIASES.put("equals", EQ);
        ALIASES.put("equal", EQ);
        ALIASES.put("neq", NE);
        ALIASES.put("notequals", NE);
        ALIASES.put("notequal", NE);
        ALIASES.put("range", BETWEEN);
        ALIASES.put("startwith", LIKE_START);
        ALIASES.put("startswith", LIKE_START);
        ALIASES.put("prefix", LIKE_START);
        ALIASES.put("endwith", LIKE_END);
        ALIASES.put("endswith", LIKE_END);
        ALIASES.put("suffix", LIKE_END);
        ALIASES.put("null", IS_NULL);
        ALIASES.put("notnull", NOT_NULL);
    }

    /**
     * 宽松解析匹配类型：忽略大小写与下划线/横线/空格，支持常用别名.
     *
     * @param input 匹配类型字符串（可为 null）
     * @return 命中返回枚举值，空白或未识别返回 null
     */
    public static MatchType of(String input) {

        return input == null ? null : ALIASES.get(normalize(input));
    }

    private static String normalize(String input) {
        return input.trim().toLowerCase()
                .replace("_", "").replace("-", "").replace(" ", "");
    }

}
