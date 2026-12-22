package com.secondhand.mapper;

import com.secondhand.entity.Product;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ProductMapper {
    List<Product> search(@Param("keyword") String keyword,
                         @Param("categoryId") Integer categoryId,
                         @Param("sort") String sort,
                         @Param("offset") int offset,
                         @Param("size") int size);

    long countSearch(@Param("keyword") String keyword,
                     @Param("categoryId") Integer categoryId);

    Product findById(@Param("id") Integer id);

    List<Product> findByUserId(@Param("userId") Integer userId);

    int insert(Product product);

    int update(Product product);

    int updateStatus(@Param("id") Integer id, @Param("userId") Integer userId, @Param("status") int status);

    /** 删除上架记录：状态置为 3（逻辑删除），保留历史订单里的商品快照 */
    int softDelete(@Param("id") Integer id, @Param("userId") Integer userId);

    int increaseViewCount(@Param("id") Integer id);

    /** 原子扣库存：只有 status=0 且库存足够时才扣成功 */
    int decreaseStock(@Param("id") Integer id, @Param("quantity") int quantity);

    int increaseStock(@Param("id") Integer id, @Param("quantity") int quantity);

    int markSoldOutIfZero(@Param("id") Integer id);

    int resetOnSaleIfSold(@Param("id") Integer id);
}
