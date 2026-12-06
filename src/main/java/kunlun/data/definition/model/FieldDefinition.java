/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.model;

import kunlun.core.Definition;

import java.io.Serializable;
import java.util.Map;

/**
 * 字段定义：描述一个字段的名称与展示信息，不携带场景语义.<br />
 * <p>本库中由 {@code @FieldMeta} 标注经字段定义器
 * （{@link kunlun.data.definition.FieldResolver}）导出.
 *
 * @author Kahle
 */
public class FieldDefinition implements Definition, Serializable {

    /**
     * 构建字段定义的便捷方法（含长描述）.<br />
     *
     * @param name 字段名（与出入参 JSON 字段名一致）
     * @param displayName 字段显示名
     * @param description 字段长描述
     * @return 字段定义
     */
    public static FieldDefinition of(String name, String displayName, String description) {
        FieldDefinition item = of(name, displayName);
        item.setDescription(description);
        return item;
    }

    /**
     * 构建字段定义的便捷方法（基础两要素）.<br />
     *
     * @param name 字段名（与出入参 JSON 字段名一致）
     * @param displayName 字段显示名
     * @return 字段定义
     */
    public static FieldDefinition of(String name, String displayName) {
        FieldDefinition item = new FieldDefinition();
        item.setName(name);
        item.setDisplayName(displayName);
        return item;
    }

    /**
     * 字段名
     */
    private String name;
    /**
     * 字段显示名（消费方本地配置可覆写，缺省用此值）
     */
    private String displayName;
    /**
     * 字段长描述（空串表示无描述）
     */
    private String description = "";
    /**
     * 字段类型（语义数据种类），标准词表见 {@link FieldTypes}，开放字符串、可自定义.
     */
    private String type;
    /**
     * 通用扩展位（开放映射）.<br />
     * 键为扩展属性名（well-known 键由场景层登记约定，自定义键建议加域前缀），
     * 值为 JSON 原始类型（Boolean / String / Number）；仅声明过的键才出现.
     */
    private Map<String, Object> extras;
    /**
     * 自由字符串扩展位
     *
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    private String extra = "";
    /**
     * 列顺序权重，纯透传、不参与导出排序
     *
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    private int sort;

    public String getName() {

        return name;
    }

    public void setName(String name) {

        this.name = name;
    }

    public String getDisplayName() {

        return displayName;
    }

    public void setDisplayName(String displayName) {

        this.displayName = displayName;
    }

    public String getDescription() {

        return description;
    }

    public void setDescription(String description) {

        this.description = description;
    }

    public String getType() {

        return type;
    }

    public void setType(String type) {

        this.type = type;
    }

    public Map<String, Object> getExtras() {

        return extras;
    }

    public void setExtras(Map<String, Object> extras) {

        this.extras = extras;
    }

    /**
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    public String getExtra() {

        return extra;
    }

    /**
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    public void setExtra(String extra) {

        this.extra = extra;
    }

    /**
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    public int getSort() {

        return sort;
    }

    /**
     * @deprecated 试验性保留，不建议消费.
     */
    @Deprecated
    public void setSort(int sort) {

        this.sort = sort;
    }

}
