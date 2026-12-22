package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.common.CurrentUser;
import com.secondhand.dto.CartAddRequest;
import com.secondhand.dto.CartUpdateRequest;
import com.secondhand.entity.CartItem;
import com.secondhand.service.CartService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<List<CartItem>> list(HttpSession session) {
        return ApiResponse.ok(cartService.list(CurrentUser.require(session)));
    }

    @PostMapping
    public ApiResponse<Void> add(@Valid @RequestBody CartAddRequest request, HttpSession session) {
        cartService.add(CurrentUser.require(session), request);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> updateQuantity(@PathVariable Integer id,
                                            @Valid @RequestBody CartUpdateRequest request,
                                            HttpSession session) {
        cartService.updateQuantity(CurrentUser.require(session), id, request.quantity());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@PathVariable Integer id, HttpSession session) {
        cartService.remove(CurrentUser.require(session), id);
        return ApiResponse.ok();
    }
}
