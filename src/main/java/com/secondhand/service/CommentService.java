package com.secondhand.service;

import com.secondhand.common.BusinessException;
import com.secondhand.dto.CommentRequest;
import com.secondhand.entity.Comment;
import com.secondhand.entity.Product;
import com.secondhand.mapper.CommentMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentService {
    private final CommentMapper commentMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;

    public CommentService(CommentMapper commentMapper, ProductMapper productMapper, OrderMapper orderMapper) {
        this.commentMapper = commentMapper;
        this.productMapper = productMapper;
        this.orderMapper = orderMapper;
    }

    public List<Comment> list(Integer productId) {
        return commentMapper.findByProductId(productId);
    }

    public Comment add(Integer userId, Integer productId, CommentRequest request) {
        Product product = productMapper.findById(productId);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        if (orderMapper.countCompleted(userId, productId) == 0) {
            throw new BusinessException(400, "购买并确认收货后才能评价该商品");
        }
        Comment comment = new Comment();
        comment.setProductId(productId);
        comment.setUserId(userId);
        comment.setRating(request.rating() == null ? 5 : request.rating());
        comment.setContent(request.content().trim());
        commentMapper.insert(comment);
        return comment;
    }
}
