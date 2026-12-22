package com.secondhand.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        @NotBlank(message = "商品标题不能为空")
        @Size(max = 200, message = "标题最多 200 个字符")
        String title,

        @Size(max = 2000, message = "描述最多 2000 个字符")
        String description,

        Integer categoryId,

        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.01", message = "价格必须大于 0")
        @Digits(integer = 8, fraction = 2, message = "价格格式不正确（最多 8 位整数、2 位小数）")
        BigDecimal price,

        @DecimalMin(value = "0.01", message = "原价必须大于 0")
        @Digits(integer = 8, fraction = 2, message = "原价格式不正确")
        BigDecimal originalPrice,

        @Size(max = 9, message = "图片最多 9 张")
        List<String> images,

        @NotNull(message = "库存不能为空")
        @Min(value = 1, message = "库存至少为 1")
        @Max(value = 9999, message = "库存过大")
        Integer stock
) {
}
