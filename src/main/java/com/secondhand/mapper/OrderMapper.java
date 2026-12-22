package com.secondhand.mapper;

import com.secondhand.entity.Order;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OrderMapper {
    Order findById(@Param("id") Integer id);

    List<Order> search(@Param("userId") Integer userId,
                       @Param("role") String role,
                       @Param("status") Integer status,
                       @Param("offset") int offset,
                       @Param("size") int size);

    long countSearch(@Param("userId") Integer userId,
                     @Param("role") String role,
                     @Param("status") Integer status);

    int insert(Order order);

    /** 带状态校验的更新：只有当前状态等于 fromStatus 才会更新成功 */
    int updateStatus(@Param("id") Integer id,
                     @Param("fromStatus") int fromStatus,
                     @Param("toStatus") int toStatus);

    int deleteById(@Param("id") Integer id);

    int countCompleted(@Param("buyerId") Integer buyerId, @Param("productId") Integer productId);
}
