/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link SortDirection#of(String)} 宽松解析与 {@link SortDirection#isAsc()} 的单元测试.
 *
 * @author Kahle
 */
public class SortDirectionTest {

    @Test
    public void testOfDescVariantsResolveToDesc() {
        assertEquals(SortDirection.DESC, SortDirection.of("desc"));
        assertEquals(SortDirection.DESC, SortDirection.of("DESC"));
        assertEquals(SortDirection.DESC, SortDirection.of(" Desc "));
        assertEquals(SortDirection.DESC, SortDirection.of("descending"));
        assertEquals(SortDirection.DESC, SortDirection.of("Descending"));
    }

    @Test
    public void testOfNullBlankOrUnknownDefaultsToAsc() {
        assertEquals(SortDirection.ASC, SortDirection.of(null));
        assertEquals(SortDirection.ASC, SortDirection.of(""));
        assertEquals(SortDirection.ASC, SortDirection.of("  "));
        assertEquals(SortDirection.ASC, SortDirection.of("asc"));
        assertEquals(SortDirection.ASC, SortDirection.of("ASC"));
        assertEquals(SortDirection.ASC, SortDirection.of("ascending"));
        assertEquals(SortDirection.ASC, SortDirection.of("whatever"));
    }

    @Test
    public void testIsAscMatchesDirection() {
        assertTrue(SortDirection.ASC.isAsc());
        assertFalse(SortDirection.DESC.isAsc());
    }

}
