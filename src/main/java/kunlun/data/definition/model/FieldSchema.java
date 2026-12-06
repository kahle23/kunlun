/*
 * Copyright (c) 2019. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.definition.model;


import java.io.Serializable;
import java.util.Collection;
import java.util.Map;

/**
 * 字段结构（入参与出参的字段定义集合，接口元数据的信封）.<br />
 * <p>配合 Web 层元数据拦截器使用：业务接口带约定参数（如 {@code _mode=metadata}）时返回本对象，
 * 入参取请求体参数类、出参取业务结果类的字段定义.
 * <p>字段名、type、extras 开关由后端决定；显示名等展示属性只是默认值，以消费端的显式配置为准；
 * extras 开关消费端只能收窄、不能放大.
 * <p>用于开发期对接：拿到接口地址即可拉取本结构、先行接入全部字段；运行时是否拉取由消费端自定.
 *
 * @author Kahle
 */
public class FieldSchema implements Serializable {

    /**
     * 入参定义（请求体参数类上标注 {@code @FieldMeta} 的字段；无请求体或未标注为空集合）
     */
    private Collection<FieldDefinition> input;
    /**
     * 出参定义（业务结果类上标注 {@code @FieldMeta} 的字段；返回值无业务泛型时为空集合）
     */
    private Collection<FieldDefinition> output;
    /**
     * 命名扩展位（预留）：存放本信封协议未预定义的附加信息，键由消费方自约定；不使用时保持 null
     */
    private Map<String, Object> others;

    public FieldSchema(Collection<FieldDefinition> input, Collection<FieldDefinition> output) {
        this.input = input;
        this.output = output;
    }

    public FieldSchema() {

    }

    public Collection<FieldDefinition> getInput() {

        return input;
    }

    public void setInput(Collection<FieldDefinition> input) {

        this.input = input;
    }

    public Collection<FieldDefinition> getOutput() {

        return output;
    }

    public void setOutput(Collection<FieldDefinition> output) {

        this.output = output;
    }

    public Map<String, Object> getOthers() {

        return others;
    }

    public void setOthers(Map<String, Object> others) {

        this.others = others;
    }

}
