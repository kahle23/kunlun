/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search;

import kunlun.data.search.model.QueryCondition;
import kunlun.data.search.model.SortField;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * {@link SearchUtil} 门面的单元测试：两族各自的路由三分（零命中/唯一命中/多命中）、
 * 注册注销与实现缓存、空参卫语句；实现均为本类内的假实现（kunlun 自身不带存储实现）.
 *
 * @author Kahle
 */
public class SearchUtilTest {

    /**
     * 排序目标的标记类型（假排序器只认领它，避免与真实存储类型耦合）.
     */
    static class SortTarget {
    }

    /**
     * 查询目标的标记类型（假查询器只认领它）.
     */
    static class QueryTarget {
    }

    /**
     * 假排序器：认领 {@link SortTarget}，记录最近一次调用入参，返回值可配.
     */
    static class FakeSorter implements Sorter {
        boolean applied = false;
        boolean result = true;
        Object lastTarget;
        Class<?> lastEntityClass;
        List<SortField> lastSortFields;
        Map<String, Object> lastOptions;

        public boolean supports(Object target) {

            return target instanceof SortTarget;
        }

        public boolean applySort(Object target, Class<?> entityClass, List<SortField> sortFields, Map<String, Object> options) {
            this.applied = true;
            this.lastTarget = target;
            this.lastEntityClass = entityClass;
            this.lastSortFields = sortFields;
            this.lastOptions = options;
            return result;
        }
    }

    /**
     * 第二个假排序器（独立实现类，用于多命中场景）.
     */
    static class FakeSorter2 extends FakeSorter {
    }

    /**
     * 假查询器：认领 {@link QueryTarget}，记录最近一次调用入参，返回值可配.
     */
    static class FakeQuerier implements Querier {
        boolean applied = false;
        boolean result = true;
        Object lastTarget;
        Class<?> lastEntityClass;
        List<QueryCondition> lastConditions;
        Map<String, Object> lastOptions;

        public boolean supports(Object target) {

            return target instanceof QueryTarget;
        }

        public boolean applyConditions(Object target, Class<?> entityClass, List<QueryCondition> conditions, Map<String, Object> options) {
            this.applied = true;
            this.lastTarget = target;
            this.lastEntityClass = entityClass;
            this.lastConditions = conditions;
            this.lastOptions = options;
            return result;
        }
    }

    /**
     * 第二个假查询器（独立实现类，用于多命中场景）.
     */
    static class FakeQuerier2 extends FakeQuerier {
    }

    /**
     * 无公开无参构造的假排序器（用于验证反射实例化失败的抛错路径）.
     */
    static class NoArgMissingSorter extends FakeSorter {
        private NoArgMissingSorter() {
        }
    }


    // region ======== Sorter：路由三分 ========

    @Test
    public void testApplySortNullTargetOrEmptyFieldsReturnsFalse() {
        // 准备：构建排序参数
        List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
        // 断言：目标为空或参数为空直接返回 false，不进路由
        assertFalse(SearchUtil.applySort(null, Object.class, fields));
        assertFalse(SearchUtil.applySort(new SortTarget(), Object.class, null));
        assertFalse(SearchUtil.applySort(new SortTarget(), Object.class, Collections.<SortField>emptyList()));
    }

    @Test
    public void testApplySortNoSupporterReturnsFalse() {
        // 准备：注册只认领 SortTarget 的实现
        FakeSorter sorter = new FakeSorter();
        SearchUtil.registerSorter(sorter);
        try {
            List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
            // 断言：普通 Object 不被任何注册实现认领，告警并忽略
            assertFalse(SearchUtil.applySort(new Object(), Object.class, fields));
            assertFalse(sorter.applied);
        } finally {
            SearchUtil.unregisterSorter(sorter.getClass());
        }
    }

    @Test
    public void testApplySortUniqueSupporterDelegatesAndPassesArgs() {
        // 准备：注册实现并构建入参（排序参数、选项包、目标）
        FakeSorter sorter = new FakeSorter();
        SearchUtil.registerSorter(sorter);
        try {
            List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
            Map<String, Object> options = new HashMap<String, Object>();
            options.put("columnMapping", new HashMap<String, String>());
            SortTarget target = new SortTarget();
            // 执行：经门面路由应用排序
            assertTrue(SearchUtil.applySort(target, Object.class, fields, options));
            // 断言：四个入参原样透传给唯一命中的实现
            assertSame(target, sorter.lastTarget);
            assertSame(Object.class, sorter.lastEntityClass);
            assertSame(fields, sorter.lastSortFields);
            assertSame(options, sorter.lastOptions);
        } finally {
            SearchUtil.unregisterSorter(sorter.getClass());
        }
    }

    @Test
    public void testApplySortImplReturnsFalseFacadeReturnsFalse() {
        // 准备：注册一个返回 false 的实现
        FakeSorter sorter = new FakeSorter();
        sorter.result = false;
        SearchUtil.registerSorter(sorter);
        try {
            List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
            // 断言：门面透传实现的返回值，实现已被调用
            assertFalse(SearchUtil.applySort(new SortTarget(), Object.class, fields));
            assertTrue(sorter.applied);
        } finally {
            SearchUtil.unregisterSorter(sorter.getClass());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testApplySortMultipleSupportersThrows() {
        // 准备：注册两个认领同一目标的实现
        FakeSorter first = new FakeSorter();
        FakeSorter2 second = new FakeSorter2();
        SearchUtil.registerSorter(first);
        SearchUtil.registerSorter(second);
        try {
            List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
            // 执行：多命中时直接抛 IllegalStateException
            SearchUtil.applySort(new SortTarget(), Object.class, fields);
        } finally {
            SearchUtil.unregisterSorter(first.getClass());
            SearchUtil.unregisterSorter(second.getClass());
        }
    }

    // endregion


    // region ======== Sorter：注册、注销与缓存 ========

    @Test
    public void testRegisterSorterSameKeyReplacesInstance() {
        // 准备：以显式 key 注册第一个实例
        FakeSorter first = new FakeSorter();
        FakeSorter second = new FakeSorter();
        SearchUtil.registerSorter(FakeSorter.class, first);
        try {
            // 执行：同 key 注册第二个实例（替换前先确认取到第一个）
            assertSame(first, SearchUtil.getSorter(FakeSorter.class));
            SearchUtil.registerSorter(FakeSorter.class, second);
            // 断言：同 key 取到的是第二个实例
            assertSame(second, SearchUtil.getSorter(FakeSorter.class));
        } finally {
            SearchUtil.unregisterSorter(FakeSorter.class);
        }
    }

    @Test
    public void testUnregisterSorterRemovedFromRouting() {
        // 准备：注册实现并构建排序参数
        FakeSorter sorter = new FakeSorter();
        SearchUtil.registerSorter(sorter);
        List<SortField> fields = Collections.singletonList(SortField.of("name", "desc"));
        // 执行：注销该实现
        SearchUtil.unregisterSorter(sorter.getClass());
        // 断言：回到零命中，不再路由也不再生效
        assertFalse(SearchUtil.applySort(new SortTarget(), Object.class, fields));
        assertFalse(sorter.applied);
    }

    @Test
    public void testGetSorterCachesSingleInstance() {
        // 准备：未注册时经 getSorter 反射实例化并缓存
        Sorter first = SearchUtil.getSorter(FakeSorter.class);
        try {
            // 断言：同实现类恒为同一实例
            Sorter second = SearchUtil.getSorter(FakeSorter.class);
            assertSame(first, second);
            assertSame(first, SearchUtil.getSorter(FakeSorter.class));
        } finally {
            SearchUtil.unregisterSorter(FakeSorter.class);
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testGetSorterNoPublicNoArgConstructorThrows() {

        SearchUtil.getSorter(NoArgMissingSorter.class);
    }

    // endregion


    // region ======== Querier：路由三分 ========

    @Test
    public void testApplyConditionsNullTargetOrEmptyConditionsReturnsFalse() {
        // 准备：构建条件参数
        List<QueryCondition> conditions = Collections.singletonList(QueryCondition.of("name", "LIKE", "张"));
        // 断言：目标为空或参数为空直接返回 false，不进路由
        assertFalse(SearchUtil.applyConditions(null, Object.class, conditions));
        assertFalse(SearchUtil.applyConditions(new QueryTarget(), Object.class, null));
        assertFalse(SearchUtil.applyConditions(new QueryTarget(), Object.class, Collections.<QueryCondition>emptyList()));
    }

    @Test
    public void testApplyConditionsNoSupporterReturnsFalse() {
        // 准备：注册只认领 QueryTarget 的实现
        FakeQuerier querier = new FakeQuerier();
        SearchUtil.registerQuerier(querier);
        try {
            List<QueryCondition> conditions = Collections.singletonList(QueryCondition.of("name", "LIKE", "张"));
            // 断言：普通 Object 不被任何注册实现认领，告警并忽略
            assertFalse(SearchUtil.applyConditions(new Object(), Object.class, conditions));
            assertFalse(querier.applied);
        } finally {
            SearchUtil.unregisterQuerier(querier.getClass());
        }
    }

    @Test
    public void testApplyConditionsUniqueSupporterDelegatesAndPassesArgs() {
        // 准备：注册实现并构建条件参数与选项包
        FakeQuerier querier = new FakeQuerier();
        SearchUtil.registerQuerier(querier);
        try {
            List<QueryCondition> conditions = Collections.singletonList(QueryCondition.of("name", "LIKE", "张"));
            Map<String, Object> options = new HashMap<String, Object>();
            QueryTarget target = new QueryTarget();
            // 执行：经门面路由应用条件
            assertTrue(SearchUtil.applyConditions(target, Object.class, conditions, options));
            // 断言：四个入参原样透传给唯一命中的实现
            assertSame(target, querier.lastTarget);
            assertSame(Object.class, querier.lastEntityClass);
            assertSame(conditions, querier.lastConditions);
            assertSame(options, querier.lastOptions);
        } finally {
            SearchUtil.unregisterQuerier(querier.getClass());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testApplyConditionsMultipleSupportersThrows() {
        // 准备：注册两个认领同一目标的实现
        FakeQuerier first = new FakeQuerier();
        FakeQuerier2 second = new FakeQuerier2();
        SearchUtil.registerQuerier(first);
        SearchUtil.registerQuerier(second);
        try {
            List<QueryCondition> conditions = Collections.singletonList(QueryCondition.of("name", "LIKE", "张"));
            // 执行：多命中时直接抛 IllegalStateException
            SearchUtil.applyConditions(new QueryTarget(), Object.class, conditions);
        } finally {
            SearchUtil.unregisterQuerier(first.getClass());
            SearchUtil.unregisterQuerier(second.getClass());
        }
    }

    // endregion


    // region ======== Querier：注册与缓存 ========

    @Test
    public void testGetQuerierCachesSingleInstance() {
        // 准备：未注册时经 getQuerier 反射实例化并缓存
        Querier first = SearchUtil.getQuerier(FakeQuerier.class);
        try {
            // 断言：同实现类恒为同一实例
            Querier second = SearchUtil.getQuerier(FakeQuerier.class);
            assertSame(first, second);
            assertSame(first, SearchUtil.getQuerier(FakeQuerier.class));
        } finally {
            SearchUtil.unregisterQuerier(FakeQuerier.class);
        }
    }

    // endregion

}
