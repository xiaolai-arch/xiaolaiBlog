package com.xiaolai.blog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MusicUpdateDTO {
    @NotBlank(message = "Music title is required")
    @Size(max = 100, message = "Music title must be at most 100 characters")
    private String title;

    @Size(max = 100, message = "Artist must be at most 100 characters")
    private String artist;

    @Size(max = 100, message = "Album must be at most 100 characters")
    private String album;

    @Size(max = 1_000_000, message = "Lyrics must be at most 1,000,000 characters")
    private String lyrics;

    @Min(value = 0, message = "Duration cannot be negative")
    @Max(value = 86_400, message = "Duration must be at most 24 hours")
    private Integer duration;
}
