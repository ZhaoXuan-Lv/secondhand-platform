package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.common.CurrentUser;
import com.secondhand.common.PageResult;
import com.secondhand.dto.ProductRequest;
import com.secondhand.entity.Product;
import com.secondhand.service.ProductService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResult<Product>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.ok(productService.search(keyword, categoryId, sort, page, size));
    }

    @GetMapping("/mine")
    public ApiResponse<List<Product>> mine(HttpSession session) {
        return ApiResponse.ok(productService.mine(CurrentUser.require(session)));
    }

    @GetMapping("/{id}")
    public ApiResponse<Product> detail(@PathVariable Integer id) {
        return ApiResponse.ok(productService.detail(id));
    }

    @PostMapping
    public ApiResponse<Product> create(@Valid @RequestBody ProductRequest request, HttpSession session) {
        return ApiResponse.ok(productService.create(CurrentUser.require(session), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Product> update(@PathVariable Integer id,
                                       @Valid @RequestBody ProductRequest request,
                                       HttpSession session) {
        return ApiResponse.ok(productService.update(CurrentUser.require(session), id, request));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> changeStatus(@PathVariable Integer id,
                                          @RequestParam int status,
                                          HttpSession session) {
        productService.changeStatus(CurrentUser.require(session), id, status);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id, HttpSession session) {
        productService.delete(CurrentUser.require(session), id);
        return ApiResponse.ok();
    }
}
