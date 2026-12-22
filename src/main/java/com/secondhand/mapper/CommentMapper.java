package com.secondhand.mapper;

import com.secondhand.entity.Comment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommentMapper {
    List<Comment> findByProductId(@Param("productId") Integer productId);

    int insert(Comment comment);
}
