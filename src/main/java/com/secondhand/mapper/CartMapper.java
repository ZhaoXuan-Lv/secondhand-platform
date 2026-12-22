package com.secondhand.mapper;

import com.secondhand.entity.Cart;
import com.secondhand.entity.CartItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CartMapper {
    List<CartItem> findByUserId(@Param("userId") Integer userId);

    Cart findById(@Param("id") Integer id);

    Cart findByUserAndProduct(@Param("userId") Integer userId, @Param("productId") Integer productId);

    int insert(Cart cart);

    int updateQuantity(@Param("id") Integer id, @Param("userId") Integer userId, @Param("quantity") Integer quantity);

    int delete(@Param("id") Integer id, @Param("userId") Integer userId);
}
