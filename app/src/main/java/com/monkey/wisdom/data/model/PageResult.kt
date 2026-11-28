package com.monkey.wisdom.data.model

/**
 * 后端统一分页结果（字段与后端 `PageResult` 一致）。
 *
 * @param T 记录类型
 */
data class PageResult<T>(
    /** 当前页记录 */
    val records: List<T> = emptyList(),
    /** 符合条件的总记录数 */
    val total: Long = 0L,
    /** 当前页码（从 1 开始） */
    val pageNum: Int = 1,
    /** 每页条数 */
    val pageSize: Int = 10,
    /** 总页数 */
    val pages: Int = 0,
    /** 是否还有下一页 */
    val hasMore: Boolean = false,
    /** 可摘货源数量（status = 1），非货源场景为 0 */
    val openCount: Long = 0L,
)
