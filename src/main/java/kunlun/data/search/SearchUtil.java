/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.search;

import kunlun.data.search.model.QueryCondition;
import kunlun.data.search.model.SortField;
import kunlun.logging.Logger;
import kunlun.logging.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static kunlun.util.Assert.notNull;

/**
 * 检索塑造门面：管理 {@link Sorter}（排序）与 {@link Querier}（查询条件）的注册与路由.<br />
 * <p>路由规则：按目标类型匹配唯一支持的实现执行；未传参数时返回 false，没有实现支持该目标时
 * 告警并返回 false，多个实现同时支持时抛 {@link IllegalStateException}.
 * <p>替换实现先 {@link #unregisterSorter(Class)} / {@link #unregisterQuerier(Class)}
 * 注销旧的，再注册新的.
 *
 * @author Kahle
 */
public final class SearchUtil {
    private static final Logger log = LoggerFactory.getLogger(SearchUtil.class);
    private static final ConcurrentMap<Class<? extends Querier>, Querier> QUERIER_MAP = new ConcurrentHashMap<Class<? extends Querier>, Querier>();
    private static final ConcurrentMap<Class<? extends Sorter>, Sorter> SORTER_MAP = new ConcurrentHashMap<Class<? extends Sorter>, Sorter>();
    private static volatile boolean initialized = false;


    // region ======== Sorter 的注册、注销和访问 ========

    /**
     * 注册排序器（显式指定 key，同 key 重复注册时替换旧实例）.
     *
     * @param key 实现类（注册 key）
     * @param instance 实现实例
     * @return 被替换的旧实例（该 key 此前未注册时为 null）
     */
    public static Sorter registerSorter(Class<? extends Sorter> key, Sorter instance) {
        notNull(key, "Parameter \"key\" must not null. ");
        notNull(instance, "Parameter \"instance\" must not null. ");
        init();
        return SORTER_MAP.put(key, instance);
    }

    /**
     * 注册排序器（按实例类型作 key）.
     *
     * @param instance 实现实例
     * @return 被替换的旧实例（该 key 此前未注册时为 null）
     */
    public static Sorter registerSorter(Sorter instance) {
        notNull(instance, "Parameter \"instance\" must not null. ");
        return registerSorter(instance.getClass(), instance);
    }

    /**
     * 注销排序器（先完成 SPI 发现，再从注册表移除）.
     *
     * @param implClass 实现类
     */
    public static void unregisterSorter(Class<? extends Sorter> implClass) {
        notNull(implClass, "Parameter \"implClass\" must not null. ");
        init();
        SORTER_MAP.remove(implClass);
    }

    /**
     * 取指定排序器实现：已注册则直接返回，否则反射无参构造并登记进注册表.<br />
     * <p>经本方法取得的实现会参与 {@link #applySort} 的路由；不想参与路由时请自行持有实例.
     *
     * @param implClass 实现类
     * @return 该实现类的实例（同实现类恒为同一实例）
     */
    public static Sorter getSorter(Class<? extends Sorter> implClass) {
        notNull(implClass, "Parameter \"implClass\" must not null. ");
        Sorter sorter = SORTER_MAP.get(implClass);
        if (sorter != null) { return sorter; }
        try {
            sorter = implClass.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("SearchUtil: cannot instantiate sorter " + implClass, e);
        }
        // 双重检查缓存：进锁后再取一次，仍无则写入并返回
        synchronized (SearchUtil.class) {
            Sorter prev = SORTER_MAP.get(implClass);
            if (prev != null) { return prev; }
            SORTER_MAP.put(implClass, sorter);
            return sorter;
        }
    }

    /**
     * 取全部已注册的排序器（快照，顺序不作保证）.
     *
     * @return 排序器列表（不可变）
     */
    public static List<Sorter> getSorters() {
        init();
        return Collections.unmodifiableList(new ArrayList<Sorter>(SORTER_MAP.values()));
    }

    // endregion


    // region ======== Querier 的注册、注销和访问 ========

    /**
     * 注册查询器（显式指定 key，同 key 重复注册时替换旧实例）.
     *
     * @param key 实现类（注册 key）
     * @param instance 实现实例
     * @return 被替换的旧实例（该 key 此前未注册时为 null）
     */
    public static Querier registerQuerier(Class<? extends Querier> key, Querier instance) {
        notNull(key, "Parameter \"key\" must not null. ");
        notNull(instance, "Parameter \"instance\" must not null. ");
        init();
        return QUERIER_MAP.put(key, instance);
    }

    /**
     * 注册查询器（按实例类型作 key）.
     *
     * @param instance 实现实例
     * @return 被替换的旧实例（该 key 此前未注册时为 null）
     */
    public static Querier registerQuerier(Querier instance) {
        notNull(instance, "Parameter \"instance\" must not null. ");
        return registerQuerier(instance.getClass(), instance);
    }

    /**
     * 注销查询器（先完成 SPI 发现，再从注册表移除）.
     *
     * @param implClass 实现类
     */
    public static void unregisterQuerier(Class<? extends Querier> implClass) {
        notNull(implClass, "Parameter \"implClass\" must not null. ");
        init();
        QUERIER_MAP.remove(implClass);
    }

    /**
     * 取指定查询器实现：已注册则直接返回，否则反射无参构造并登记进注册表.<br />
     * <p>经本方法取得的实现会参与 {@link #applyConditions} 的路由；
     * 不想参与路由时请自行持有实例.
     *
     * @param implClass 实现类
     * @return 该实现类的实例（同实现类恒为同一实例）
     */
    public static Querier getQuerier(Class<? extends Querier> implClass) {
        notNull(implClass, "Parameter \"implClass\" must not null. ");
        Querier querier = QUERIER_MAP.get(implClass);
        if (querier != null) { return querier; }
        try {
            querier = implClass.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("SearchUtil: cannot instantiate querier " + implClass, e);
        }
        // 双重检查缓存：进锁后再取一次，仍无则写入并返回
        synchronized (SearchUtil.class) {
            Querier prev = QUERIER_MAP.get(implClass);
            if (prev != null) { return prev; }
            QUERIER_MAP.put(implClass, querier);
            return querier;
        }
    }

    /**
     * 取全部已注册的查询器（快照，顺序不作保证）.
     *
     * @return 查询器列表（不可变）
     */
    public static List<Querier> getQueriers() {
        init();
        return Collections.unmodifiableList(new ArrayList<Querier>(QUERIER_MAP.values()));
    }

    // endregion


    // region ======== 执行型（路由 + 委托） ========

    /**
     * 应用自定义排序（无扩展选项的便捷重载）.
     *
     * @param target 排序目标对象
     * @param entityClass 主实体类型
     * @param sortFields 调用方传入的排序参数（可为空）
     * @return 有任意一项排序实际生效返回 true
     */
    public static boolean applySort(Object target, Class<?> entityClass, List<SortField> sortFields) {

        return applySort(target, entityClass, sortFields, null);
    }

    /**
     * 应用自定义排序：按排序目标类型路由到支持的 {@link Sorter} 执行.
     *
     * @param target 排序目标对象
     * @param entityClass 主实体类型
     * @param sortFields 调用方传入的排序参数（可为空）
     * @param options 透传给排序器的扩展选项（可为 null，语义由各实现约定）
     * @return 有任意一项排序实际生效返回 true
     */
    public static boolean applySort(Object target, Class<?> entityClass, List<SortField> sortFields, Map<String, Object> options) {
        if (target == null || sortFields == null || sortFields.isEmpty()) { return false; }
        init();
        // 收集全部支持的实现：多于一个即是注册表状态冲突（唯一命中规则下遍历顺序不影响选择）
        List<Sorter> matches = null;
        for (Sorter sorter : SORTER_MAP.values()) {
            if (!sorter.supports(target)) { continue; }
            if (matches == null) { matches = new ArrayList<Sorter>(); }
            matches.add(sorter);
        }
        if (matches == null) {
            log.warn("SearchUtil: no Sorter supports target [{}], sort fields ignored", target.getClass().getName());
            return false;
        }
        if (matches.size() > 1) {
            throw new IllegalStateException("SearchUtil: " + matches.size() + " Sorters all support target ["
                    + target.getClass().getName() + "], only one active sorter per target type is allowed; "
                    + "candidates: " + matches + ". "
                    + "Unregister the redundant one or resolve explicitly via getSorter(Class). ");
        }
        return matches.get(0).applySort(target, entityClass, sortFields, options);
    }

    /**
     * 应用查询条件（无扩展选项的便捷重载）.
     *
     * @param target 查询目标对象
     * @param entityClass 主实体类型
     * @param conditions 调用方传入的条件参数（可为空）
     * @return 有任意一项条件实际生效返回 true
     */
    public static boolean applyConditions(Object target, Class<?> entityClass, List<QueryCondition> conditions) {

        return applyConditions(target, entityClass, conditions, null);
    }

    /**
     * 应用查询条件：按查询目标类型路由到支持的 {@link Querier} 执行.
     *
     * @param target 查询目标对象
     * @param entityClass 主实体类型
     * @param conditions 调用方传入的条件参数（可为空）
     * @param options 透传给查询器的扩展选项（可为 null，语义由各实现约定）
     * @return 有任意一项条件实际生效返回 true
     */
    public static boolean applyConditions(Object target, Class<?> entityClass, List<QueryCondition> conditions, Map<String, Object> options) {
        if (target == null || conditions == null || conditions.isEmpty()) { return false; }
        init();
        // 收集全部支持的实现：多于一个即是注册表状态冲突（唯一命中规则下遍历顺序不影响选择）
        List<Querier> matches = null;
        for (Querier querier : QUERIER_MAP.values()) {
            if (!querier.supports(target)) { continue; }
            if (matches == null) { matches = new ArrayList<Querier>(); }
            matches.add(querier);
        }
        if (matches == null) {
            log.warn("SearchUtil: no Querier supports target [{}], conditions ignored", target.getClass().getName());
            return false;
        }
        if (matches.size() > 1) {
            throw new IllegalStateException("SearchUtil: " + matches.size() + " Queriers all support target ["
                    + target.getClass().getName() + "], only one active querier per target type is allowed; "
                    + "candidates: " + matches + ". "
                    + "Unregister the redundant one or resolve explicitly via getQuerier(Class). ");
        }
        return matches.get(0).applyConditions(target, entityClass, conditions, options);
    }

    // endregion


    // region ======== 私有的辅助方法 ========

    /**
     * 经 SPI 发现并注册两族的全部实现（仅执行一次）.
     */
    private static void init() {
        if (initialized) { return; }
        synchronized (SearchUtil.class) {
            if (initialized) { return; }
            Set<ClassLoader> loaders = new LinkedHashSet<ClassLoader>();
            ClassLoader tccl = Thread.currentThread().getContextClassLoader();
            if (tccl != null) { loaders.add(tccl); }
            ClassLoader interfaceLoader = Sorter.class.getClassLoader();
            if (interfaceLoader != null) { loaders.add(interfaceLoader); }
            ClassLoader systemLoader = ClassLoader.getSystemClassLoader();
            if (systemLoader != null) { loaders.add(systemLoader); }
            discoverSpi(loaders, Sorter.class, SORTER_MAP);
            discoverSpi(loaders, Querier.class, QUERIER_MAP);
            initialized = true;
        }
    }

    /**
     * 某一族 SPI 的通用发现：先 ServiceLoader，全部来源皆未发现时再手动兜底；
     * 发现的实现经 putIfAbsent 去重登记进注册表.<br />
     * <p>手动兜底治部分托管类加载器环境下 getResources 枚举失效的老坑
     * （ServiceLoader 找不到实现，但 getResource 能定位到注册文件）.
     *
     * @param loaders 候选 ClassLoader 集合
     * @param spiType SPI 接口类型
     * @param registry 该族的注册表（实现类 → 实例）
     */
    private static <T> void discoverSpi(Set<ClassLoader> loaders, Class<T> spiType,
                                        ConcurrentMap<Class<? extends T>, T> registry) {
        int found = 0;
        for (ClassLoader loader : loaders) {
            try {
                for (T impl : ServiceLoader.load(spiType, loader)) {
                    registry.putIfAbsent((Class<? extends T>) impl.getClass(), impl);
                    found++;
                }
            } catch (Throwable e) {
                log.debug("SearchUtil: SPI discovery failed for loader [" + loader + "]", e);
            }
        }
        if (found == 0) {
            for (ClassLoader loader : loaders) {
                found += discoverManually(loader, spiType, registry);
            }
        }
        if (found == 0) {
            log.debug("SearchUtil: no implementation of " + spiType.getName() + " found via SPI; "
                    + "register manually or add META-INF/services/" + spiType.getName());
        }
    }

    /**
     * 兜底发现：直读 SPI 注册文件，逐行解析实现类并实例化.
     *
     * @return 实际发现并登记的实现数
     */
    private static <T> int discoverManually(ClassLoader loader, Class<T> spiType,
                                            ConcurrentMap<Class<? extends T>, T> registry) {
        if (loader == null) { return 0; }
        String path = "META-INF/services/" + spiType.getName();
        URL url = loader.getResource(path);
        if (url == null) { return 0; }
        int found = 0;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(url.openStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                int comment = line.indexOf('#');
                if (comment >= 0) { line = line.substring(0, comment); }
                line = line.trim();
                if (line.isEmpty()) { continue; }
                Class<?> implClass = Class.forName(line, true, loader);
                if (!spiType.isAssignableFrom(implClass)) { continue; }
                registry.putIfAbsent((Class<? extends T>) implClass, spiType.cast(implClass.newInstance()));
                found++;
            }
        } catch (Throwable e) {
            log.debug("SearchUtil: manual SPI discovery failed for [" + url + "]", e);
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (IOException ignored) { }
            }
        }
        return found;
    }

    // endregion


    // region ======== 私有的构造方法 ========

    private SearchUtil() {

        throw new UnsupportedOperationException("Don't allow instantiation. ");
    }

    // endregion

}
