/*
 * Copyright (c) 2018. the original author or authors.
 * Kunlun is licensed under the "LICENSE" file in the project's root directory.
 */

package kunlun.data.currency;

import kunlun.data.currency.model.CurrencyColumn;
import kunlun.data.currency.model.CurrencyRow;

import java.util.List;

/**
 * 金额多币种处理器（纯计算，不做自动填充）：按列配置
 * （{@link kunlun.data.currency.model.CurrencyColumn}）逐行换算金额字段为目标币种，
 * 返回各行的换算结果（{@link kunlun.data.currency.model.CurrencyRow} 列表）.
 *
 * @author Kahle
 * @see kunlun.data.currency.support.DefaultCurrencyColumnProcessor
 */
public interface CurrencyColumnProcessor {

    /**
     * 换算数据的目标币种金额（纯计算，不修改入参，也不做任何填充）.
     *
     * @param columns 按列配置（可为空，为空时返回空列表）
     * @param rowIdField 行 id 字段名（结果 rowId 的来源，空白按 "id" 处理）
     * @param data 行数据（任意对象的列表，如结果 DTO；金额字段名与行 id 字段名按其属性解析）
     * @return 换算结果（每行一项，顺序同行数据），无可换算内容返回空列表
     */
    List<CurrencyRow> process(List<CurrencyColumn> columns, String rowIdField, List<?> data);

}
