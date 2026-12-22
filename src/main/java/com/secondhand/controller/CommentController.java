package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.common.CurrentUser;
import com.secondhand.dto.CommentRequest;
import com.secondhand.entity.Comment;
import com.secondhand.service.CommentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products/{productId}/comments")
public class CommentController {
    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public ApiResponse<List<Comment>> list(@PathVariable Integer productId) {
        return ApiResponse.ok(commentService.list(productId));
    }

    @PostMapping
    public ApiResponse<Comment> add(@PathVariable Integer productId,
                                    @Valid @RequestBody CommentRequest request,
                                    HttpSession session) {
        return ApiResponse.ok(commentService.add(CurrentUser.require(session), productId, request));
    }
}
