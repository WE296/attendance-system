package com.example.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 自定义 BaseMapper — 消除 JDK 21 对以下方法的重载歧义：
 * <ul>
 *   <li>insert(T)      vs insert(Collection&lt;T&gt;)       →  用 insertOne(T)</li>
 *   <li>updateById(T)  vs updateById(Collection&lt;T&gt;)   →  用 updateOne(T)</li>
 * </ul>
 */
public interface CustomBaseMapper<T> extends BaseMapper<T> {

    /** 插入单条（JDK 21 安全版） */
    @SuppressWarnings({"rawtypes", "unchecked"})
    default int insertOne(T entity) {
        return ((BaseMapper) this).insert(entity);
    }

    /** 按 ID 更新单条（JDK 21 安全版） */
    @SuppressWarnings({"rawtypes", "unchecked"})
    default int updateOne(T entity) {
        return ((BaseMapper) this).updateById(entity);
    }
}
