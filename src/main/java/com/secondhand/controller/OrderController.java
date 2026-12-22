package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.common.CurrentUser;
import com.secondhand.common.PageResult;
import com.secondhand.dto.OrderCreateRequest;
import com.secondhand.entity.Order;
import com.secondhand.service.OrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ApiResponse<Order> create(@Valid @RequestBody OrderCreateRequest request, HttpSession session) {
        return ApiResponse.ok(orderService.create(CurrentUser.require(session), request));
    }

    @GetMapping
    public ApiResponse<PageResult<Order>> list(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpSession session) {
        return ApiResponse.ok(orderService.list(CurrentUser.require(session), role, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Order> detail(@PathVariable Integer id, HttpSession session) {
        return ApiResponse.ok(orderService.detail(CurrentUser.require(session), id));
    }

    @PostMapping("/{id}/pay")
    public ApiResponse<Order> pay(@PathVariable Integer id, HttpSession session) {
        return ApiResponse.ok(orderService.pay(CurrentUser.require(session), id));
    }

    @PostMapping("/{id}/ship")
    public ApiResponse<Order> ship(@PathVariable Integer id, HttpSession session) {
        return ApiResponse.ok(orderService.ship(CurrentUser.require(session), id));
    }

    @PostMapping("/{id}/confirm")
    public ApiResponse<Order> confirm(@PathVariable Integer id, HttpSession session) {
        return ApiResponse.ok(orderService.confirm(CurrentUser.require(session), id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Order> cancel(@PathVariable Integer id, HttpSession session) {
        return ApiResponse.ok(orderService.cancel(CurrentUser.require(session), id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id, HttpSession session) {
        orderService.delete(CurrentUser.require(session), id);
        return ApiResponse.ok();
    }
}
