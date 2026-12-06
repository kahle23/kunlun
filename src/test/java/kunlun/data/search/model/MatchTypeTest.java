/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * {@link MatchType#of(String)} 宽松解析与别名表的单元测试.
 *
 * @author Kahle
 */
public class MatchTypeTest {

    @Test
    public void testOfEnumNameResolvesSelf() {

        for (MatchType type : MatchType.values()) {
            assertEquals(type, MatchType.of(type.name()));
        }
    }

    @Test
    public void testOfIgnoresCaseAndSeparators() {
        assertEquals(MatchType.NOT_LIKE, MatchType.of("not_like"));
        assertEquals(MatchType.NOT_LIKE, MatchType.of("NotLike"));
        assertEquals(MatchType.NOT_LIKE, MatchType.of("NOT LIKE"));
        assertEquals(MatchType.NOT_LIKE, MatchType.of(" not-like "));
        assertEquals(MatchType.EQ, MatchType.of(" EQ "));
        assertEquals(MatchType.LIKE_START, MatchType.of("likeStart"));
        assertEquals(MatchType.BETWEEN, MatchType.of("Between"));
    }

    @Test
    public void testOfCommonAliasesResolveToBusinessEnum() {
        assertEquals(MatchType.EQ, MatchType.of("equals"));
        assertEquals(MatchType.EQ, MatchType.of("equal"));
        assertEquals(MatchType.NE, MatchType.of("neq"));
        assertEquals(MatchType.NE, MatchType.of("notequals"));
        assertEquals(MatchType.NE, MatchType.of("notequal"));
        assertEquals(MatchType.BETWEEN, MatchType.of("range"));
        assertEquals(MatchType.LIKE_START, MatchType.of("startwith"));
        assertEquals(MatchType.LIKE_START, MatchType.of("startswith"));
        assertEquals(MatchType.LIKE_START, MatchType.of("prefix"));
        assertEquals(MatchType.LIKE_END, MatchType.of("endwith"));
        assertEquals(MatchType.LIKE_END, MatchType.of("endswith"));
        assertEquals(MatchType.LIKE_END, MatchType.of("suffix"));
        assertEquals(MatchType.IS_NULL, MatchType.of("null"));
        assertEquals(MatchType.NOT_NULL, MatchType.of("notnull"));
    }

    @Test
    public void testNotEmptyResolvesLeniently() {
        // 无值型新增档位：枚举名随归一化注册自动可解析（名称形态忽略大小写与分隔符）
        assertEquals(MatchType.NOT_EMPTY, MatchType.of("notEmpty"));
        assertEquals(MatchType.NOT_EMPTY, MatchType.of("NOT_EMPTY"));
        assertEquals(MatchType.NOT_EMPTY, MatchType.of("not_empty"));
        assertEquals(MatchType.NOT_EMPTY, MatchType.of(" not-empty "));
    }

    @Test
    public void testOfBlankOrUnknownReturnsNull() {
        assertNull(MatchType.of(null));
        assertNull(MatchType.of(""));
        assertNull(MatchType.of("   "));
        assertNull(MatchType.of("unknownType"));
    }

}
