package com.monkey.wisdom.data.model.request

/**
 * 冻结明细查询条件，字段与后端 `FrozenDetailQueryRequest` 对齐。
 *
 * 用户身份由后端从登录会话回填，客户端只需传分页参数（与 [IncomeExpenseQuery] 一致）。
 */
data class FrozenDetailQuery(
    /** 页码，从 1 开始 */
    val pageNum: Int,
    /** 每页条数，默认 20（后端上限 100） */
    val pageSize: Int,
)
