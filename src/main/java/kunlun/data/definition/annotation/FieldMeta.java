/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.annotation;

import kunlun.core.annotation.Kv;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段元数据标注：标注在字段上（典型如出入参 DTO，不限于该场景），供动态表头、导出表头、
 * 变动日志等界面场景消费.<br />
 * <p>由字段定义器（{@link kunlun.data.definition.FieldResolver}）解析为字段定义
 * （{@link kunlun.data.definition.model.FieldDefinition}）；
 * 默认只导出标注字段（白名单为默认策略），具体导出策略由解析器实现者决定.
 *
 * @author Kahle
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FieldMeta {

    /**
     * 字段显示名（界面给人看的名字；默认空串表示未指定，新标注建议显式给出）.<br />
     *
     * @return 字段显示名
     */
    String displayName() default "";

    /**
     * 字段长描述（表头问号提示等需要展开说明的场景）.<br />
     *
     * @return 字段长描述（空串表示无描述）
     */
    String description() default "";

    /**
     * 场景化扩展属性（kv 数组）.<br />
     * 键的登记与值语义由场景层约定.
     *
     * @return 扩展属性数组（无声明为空数组）
     */
    Kv[] extras() default {};

    /**
     * 自由字符串扩展位（纯透传）.<br />
     *
     * @return 自由扩展信息
     * @deprecated 试验性保留，新标注不建议使用.
     */
    @Deprecated
    String extra() default "";

    /**
     * 列顺序权重（纯透传，不参与导出排序）.<br />
     *
     * @return 列顺序权重
     * @deprecated 试验性保留，新标注不建议使用.
     */
    @Deprecated
    int sort() default 0;

}
