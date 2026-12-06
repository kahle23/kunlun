/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 字段 extras 扩展位的 well-known 键登记表.<br />
 * <p>{@link FieldDefinition#getExtras()} 是开放映射：well-known 键在本类登记，未登记的自定义键
 * 由各域自行约定（建议加域前缀，如 {@code oa.asset.xxx}）.
 * <p>布尔键（见 {@link #isBooleanKey(String)}）在解析时把注解的字符串值收敛为 Boolean 产出.
 *
 * @author Kahle
 */
public class ExtrasKeys {

    /**
     * 前端列头排序入口是否显示（仅界面开关，与后端排序白名单无关）
     */
    public static final String SORTABLE = "sortable";

    /**
     * 前端列头筛选入口是否显示（仅界面开关，与后端筛选白名单无关）
     */
    public static final String FILTERABLE = "filterable";

    /**
     * 登记为布尔语义的键集合
     */
    private static final Set<String> BOOLEAN_KEYS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(SORTABLE, FILTERABLE)));

    /**
     * 判断键是否登记为布尔语义.<br />
     *
     * @param key 扩展键名
     * @return true = 布尔语义键
     */
    public static boolean isBooleanKey(String key) {

        return key != null && BOOLEAN_KEYS.contains(key);
    }

    private ExtrasKeys() {

    }

}
