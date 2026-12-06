/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition;

import kunlun.core.annotation.Kv;
import kunlun.data.definition.model.FieldDefinition;
import kunlun.data.definition.annotation.FieldMeta;
import kunlun.data.definition.support.AnnotationFieldResolver;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * {@link FieldUtil} 字段词汇表门面的单元测试：父类链就近路由（特定类型覆盖 / Object 兜底）、
 * Object 槽懒加载与禁注销、内置注解解析的导出规则（白名单 / 预设覆盖与补齐 / 布尔键收敛 /
 * 缓存）；自定义解析器为本类内的假实现（只回固定结果）.
 *
 * @author Kahle
 */
public class FieldUtilTest {

    /**
     * 父类 DTO：两个字段均标注（子类字段在前、父类在后的导出顺序测试数据）.
     */
    static class BaseDto {
        @FieldMeta(displayName = "主键")
        private Long id;
        @FieldMeta(displayName = "备注")
        private String remark;
    }

    /**
     * 子类 DTO：含标注字段、未标注字段（白名单外）与带 kv 扩展的字段.
     */
    static class SubDto extends BaseDto {
        @FieldMeta(displayName = "名称")
        private String name;
        private String secret;
        @FieldMeta(displayName = "状态", extras = {@Kv(k = "sortable", v = "true"), @Kv(k = "oa.custom", v = "yes")})
        private Integer status;
    }

    /**
     * 假解析器：只回固定结果，预设方法不可用（预设是注解实现的类级能力，与假实现无关）.
     */
    static class FixedResolver implements FieldResolver {
        private final Collection<FieldDefinition> result;

        FixedResolver(Collection<FieldDefinition> result) {

            this.result = result;
        }

        public void registerPresetFields(FieldDefinition... fields) {

            throw new UnsupportedOperationException("Not supported. ");
        }

        public void unregisterPresetFields(String... names) {

            throw new UnsupportedOperationException("Not supported. ");
        }

        public Collection<FieldDefinition> resolve(Class<?> clazz) {

            return result;
        }
    }

    /**
     * 取字段名列表（断言辅助）.
     */
    private static List<String> names(Collection<FieldDefinition> fields) {
        List<String> names = new ArrayList<String>();
        for (FieldDefinition field : fields) { names.add(field.getName()); }
        return names;
    }

    /**
     * 恢复 Object.class 全局默认槽位为内置注解实现（覆盖型测试的清理动作）.
     */
    private static void restoreObjectSlot() {

        FieldUtil.registerFieldResolver(Object.class, new AnnotationFieldResolver());
    }


    // region ======== 内置注解解析的导出规则 ========

    @Test
    public void testResolveFieldsExportsOnlyAnnotatedFieldsChildFirst() {
        // 导出白名单 = 标注字段；子类字段在前、父类在后；未标注的 secret 不导出
        List<String> ns = names(FieldUtil.resolveFields(SubDto.class));
        assertFalse("Annotated field \"name\" should be exported. ", ns.indexOf("name") == -1);
        assertFalse("Annotated field \"status\" should be exported. ", ns.indexOf("status") == -1);
        assertFalse("Inherited annotated field \"id\" should be exported. ", ns.indexOf("id") == -1);
        assertFalse("Inherited annotated field \"remark\" should be exported. ", ns.indexOf("remark") == -1);
        assertFalse("Unannotated field \"secret\" must not be exported. ", ns.contains("secret"));
        // 子类字段在前、父类在后（仅比较跨类相对顺序，类内顺序不作保证）
        assertTrue("Child fields should come before parent fields. ", ns.indexOf("name") < ns.indexOf("id"));
    }

    @Test
    public void testResolveFieldsConvertsBooleanKeysAndPassesThroughUnregistered() {
        // 登记布尔键（sortable）产出真布尔；未登记键（oa.custom）原样透传字符串
        FieldDefinition status = null;
        for (FieldDefinition field : FieldUtil.resolveFields(SubDto.class)) {
            if ("status".equals(field.getName())) { status = field; break; }
        }
        assertFalse("Field \"status\" should exist. ", status == null);
        assertEquals("Registered boolean key should be converted to Boolean. ", Boolean.TRUE, status.getExtras().get("sortable"));
        assertEquals("Unregistered key should stay a raw string. ", "yes", status.getExtras().get("oa.custom"));
    }

    @Test
    public void testResolveFieldsCachesResultInstance() {
        // 进程内缓存：同一结果类两次解析返回同一实例
        Collection<FieldDefinition> first = FieldUtil.resolveFields(SubDto.class);
        Collection<FieldDefinition> second = FieldUtil.resolveFields(SubDto.class);
        assertSame("Second resolve should hit the in-process cache. ", first, second);
    }

    @Test
    public void testResolveFieldsNullClassThrows() {
        try {
            FieldUtil.resolveFields(null);
            fail("resolveFields(null) should throw IllegalArgumentException. ");
        } catch (IllegalArgumentException e) {
            // 预期路径：空参卫语句
        }
    }

    // endregion


    // region ======== 父类链就近路由 ========

    @Test
    public void testResolveFieldsRoutesToNearestRegisteredResolver() {
        // 注册子类专属解析器：SubDto 就近命中假实现，父类 BaseDto 不受影响走注解默认
        List<FieldDefinition> fixed = Collections.singletonList(FieldDefinition.of("fixed", "固定列"));
        FieldUtil.registerFieldResolver(SubDto.class, new FixedResolver(fixed));
        try {
            Collection<FieldDefinition> forSub = FieldUtil.resolveFields(SubDto.class);
            assertEquals("SubDto should hit its own registered resolver. ", 1, forSub.size());
            assertEquals("SubDto should hit its own registered resolver. ", "fixed", forSub.iterator().next().getName());
            // 父类未被注册：就近路由不波及，仍走注解默认（id / remark）
            List<String> forBase = names(FieldUtil.resolveFields(BaseDto.class));
            assertEquals("BaseDto should fall through to the annotation default. ", Arrays.asList("id", "remark"), forBase);
        } finally {
            FieldUtil.unregisterFieldResolver(SubDto.class);
        }
    }

    @Test
    public void testRegisterOverridesAndUnregisterRestoresDefault() {
        // 覆盖父类槽位：SubDto 沿父类链命中 BaseDto 的假实现；注销后回落注解默认
        List<FieldDefinition> fixed = Collections.singletonList(FieldDefinition.of("fixed", "固定列"));
        FieldUtil.registerFieldResolver(BaseDto.class, new FixedResolver(fixed));
        try {
            List<String> ns = names(FieldUtil.resolveFields(SubDto.class));
            assertEquals("SubDto should route to the parent-slot override. ", Collections.singletonList("fixed"), ns);
        } finally {
            FieldUtil.unregisterFieldResolver(BaseDto.class);
        }
        // 注销后回落：重新导出应为注解默认（含未标注过滤），不再是假实现
        List<String> restored = names(FieldUtil.resolveFields(SubDto.class));
        assertFalse("Restored export should not come from the fake resolver. ", restored.contains("fixed"));
    }

    @Test
    public void testGetFieldResolverObjectSlotLazilyLoadsDefault() {
        // Object.class 全局默认槽位：懒加载内置注解实现，且同槽位恒为同一实例
        kunlun.data.definition.FieldResolver resolver = FieldUtil.getFieldResolver(Object.class);
        assertFalse("Object slot should lazily load the built-in annotation resolver. ", resolver == null);
        assertSame("Object slot should be stable across calls. ", resolver, FieldUtil.getFieldResolver(Object.class));
        assertTrue("Default resolver should be the annotation-based one. ",
                resolver instanceof AnnotationFieldResolver);
        // 非 Object 且未注册：返回 null（不走父类链）
        assertTrue("Non-registered specific type should resolve to null. ",
                FieldUtil.getFieldResolver(SubDto.class) == null);
    }

    @Test
    public void testUnregisterObjectSlotForbidden() {
        // 全局兜底必须恒在：Object.class 槽位不允许注销
        try {
            FieldUtil.unregisterFieldResolver(Object.class);
            fail("Unregistering Object.class slot should throw IllegalArgumentException. ");
        } catch (IllegalArgumentException e) {
            // 预期路径
        }
        // 禁注销后兜底仍然可用
        assertFalse("Object slot default must survive the forbidden unregister. ",
                FieldUtil.getFieldResolver(Object.class) == null);
    }

    // endregion


    // region ======== 预设字段（按字段名全局生效，与类型路由正交） ========

    @Test
    public void testPresetFieldsOverrideAnnotationAndFillUnannotated() {
        // 预设同名覆盖注解（id），并补齐导出未标注字段（secret）；结束必须清理全局注册
        AnnotationFieldResolver resolver = (AnnotationFieldResolver) FieldUtil.getFieldResolver(Object.class);
        resolver.registerPresetFields(
                FieldDefinition.of("id", "主键(预设)"),
                FieldDefinition.of("secret", "密文(预设)"));
        try {
            List<FieldDefinition> fields = new ArrayList<FieldDefinition>(FieldUtil.resolveFields(SubDto.class));
            List<String> ns = names(fields);
            assertTrue("Preset-filled unannotated field should be exported. ", ns.contains("secret"));
            boolean presetApplied = false;
            for (FieldDefinition field : fields) {
                if ("id".equals(field.getName())) {
                    assertEquals("Preset should override the annotation display name. ", "主键(预设)", field.getDisplayName());
                    presetApplied = true;
                }
            }
            assertTrue("Preset should override the annotated field. ", presetApplied);
        } finally {
            resolver.unregisterPresetFields("id", "secret");
        }
        // 清理后回落：secret 不再导出，id 恢复注解显示名
        List<FieldDefinition> restored = new ArrayList<FieldDefinition>(FieldUtil.resolveFields(SubDto.class));
        assertFalse("Unannotated field should not be exported after preset cleanup. ", names(restored).contains("secret"));
        for (FieldDefinition field : restored) {
            if ("id".equals(field.getName())) {
                assertEquals("Annotation display name should be restored. ", "主键", field.getDisplayName());
            }
        }
    }

    @Test
    public void testPresetRegistrationClearsCache() {
        // 预设注册/注销清空导出缓存：后注册的定义即时生效（不走旧缓存）
        AnnotationFieldResolver resolver = (AnnotationFieldResolver) FieldUtil.getFieldResolver(Object.class);
        Collection<FieldDefinition> before = FieldUtil.resolveFields(BaseDto.class);
        resolver.registerPresetFields(FieldDefinition.of("id", "主键(预设)"));
        try {
            Collection<FieldDefinition> after = FieldUtil.resolveFields(BaseDto.class);
            assertFalse("Preset registration must invalidate the cached export. ", before == after);
            for (FieldDefinition field : after) {
                if ("id".equals(field.getName())) {
                    assertEquals("New preset should take effect immediately. ", "主键(预设)", field.getDisplayName());
                }
            }
        } finally {
            resolver.unregisterPresetFields("id");
        }
    }

    // endregion

}
