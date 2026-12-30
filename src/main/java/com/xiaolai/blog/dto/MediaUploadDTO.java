package com.xiaolai.blog.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MediaUploadDTO {
    @Size(max = 200, message = "Media title must be at most 200 characters")
    private String title;

    @Positive(message = "Category id must be positive")
    private Long categoryId;
}
