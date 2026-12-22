package com.secondhand.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "评价内容不能为空")
        @Size(max = 500, message = "评价内容最多 500 个字符")
        String content,

        @Min(value = 1, message = "评分应在 1-5 之间")
        @Max(value = 5, message = "评分应在 1-5 之间")
        Integer rating
) {
}
