package com.secondhand.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderCreateRequest(
        @NotNull(message = "商品 id 不能为空") Integer productId,
        @Min(value = 1, message = "购买数量至少为 1") Integer quantity
) {
}
