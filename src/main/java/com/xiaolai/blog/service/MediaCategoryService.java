package com.xiaolai.blog.service;

import com.xiaolai.blog.entity.MediaCategory;
import com.xiaolai.blog.dto.MediaCategoryDTO;

import java.util.List;

public interface MediaCategoryService {
    List<MediaCategory> getAll();
    MediaCategory getById(Long id);
    MediaCategory getBySlug(String slug);
    MediaCategory create(MediaCategoryDTO dto);
    MediaCategory update(Long id, MediaCategoryDTO dto);
    void delete(Long id);
}
