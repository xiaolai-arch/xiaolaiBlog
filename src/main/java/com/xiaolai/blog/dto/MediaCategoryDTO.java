package com.xiaolai.blog.dto;

import com.xiaolai.blog.common.validation.SlugUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MediaCategoryDTO {
    @NotBlank(message = "Media category name is required")
    @Size(max = 50, message = "Media category name must be at most 50 characters")
    private String name;

    @Size(max = 100, message = "Media category slug must be at most 100 characters")
    @Pattern(regexp = SlugUtils.PATTERN, message = "Media category slug can only contain letters, numbers and single hyphens")
    private String slug;

    @Size(max = 200, message = "Media category description must be at most 200 characters")
    private String description;
}
