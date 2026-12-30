package com.xiaolai.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolai.blog.common.exception.BlogException;
import com.xiaolai.blog.common.validation.SlugUtils;
import com.xiaolai.blog.dto.MediaCategoryDTO;
import com.xiaolai.blog.entity.Media;
import com.xiaolai.blog.entity.MediaCategory;
import com.xiaolai.blog.mapper.MediaCategoryMapper;
import com.xiaolai.blog.mapper.MediaMapper;
import com.xiaolai.blog.service.MediaCategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MediaCategoryServiceImpl implements MediaCategoryService {

    private final MediaCategoryMapper mediaCategoryMapper;
    private final MediaMapper mediaMapper;

    public MediaCategoryServiceImpl(MediaCategoryMapper mediaCategoryMapper, MediaMapper mediaMapper) {
        this.mediaCategoryMapper = mediaCategoryMapper;
        this.mediaMapper = mediaMapper;
    }

    @Override
    public List<MediaCategory> getAll() {
        return mediaCategoryMapper.selectList(null);
    }

    @Override
    public MediaCategory getById(Long id) {
        MediaCategory cat = mediaCategoryMapper.selectById(id);
        if (cat == null) throw new BlogException(404, "Media category not found");
        return cat;
    }

    @Override
    public MediaCategory getBySlug(String slug) {
        return mediaCategoryMapper.selectOne(
            new LambdaQueryWrapper<MediaCategory>().eq(MediaCategory::getSlug, slug));
    }

    @Override
    public MediaCategory create(MediaCategoryDTO dto) {
        String name = dto.getName().trim();
        String slug = resolveSlug(dto.getSlug(), name, null);
        if (mediaCategoryMapper.selectCount(
                new LambdaQueryWrapper<MediaCategory>().eq(MediaCategory::getName, name)) > 0) {
            throw new BlogException(422, "Category name already exists");
        }
        if (mediaCategoryMapper.selectCount(
                new LambdaQueryWrapper<MediaCategory>().eq(MediaCategory::getSlug, slug)) > 0) {
            throw new BlogException(422, "Category slug already exists");
        }
        MediaCategory cat = new MediaCategory();
        cat.setName(name);
        cat.setSlug(slug);
        cat.setDescription(blankToNull(dto.getDescription()));
        mediaCategoryMapper.insert(cat);
        return cat;
    }

    @Override
    public MediaCategory update(Long id, MediaCategoryDTO dto) {
        MediaCategory cat = getById(id);
        String name = dto.getName().trim();
        String slug = resolveSlug(dto.getSlug(), name, cat.getSlug());
        if (mediaCategoryMapper.selectCount(new LambdaQueryWrapper<MediaCategory>()
                .eq(MediaCategory::getName, name).ne(MediaCategory::getId, id)) > 0) {
            throw new BlogException(422, "Category name already exists");
        }
        if (mediaCategoryMapper.selectCount(new LambdaQueryWrapper<MediaCategory>()
                .eq(MediaCategory::getSlug, slug).ne(MediaCategory::getId, id)) > 0) {
            throw new BlogException(422, "Category slug already exists");
        }
        cat.setName(name);
        cat.setSlug(slug);
        cat.setDescription(blankToNull(dto.getDescription()));
        mediaCategoryMapper.updateById(cat);
        return cat;
    }

    private String resolveSlug(String requested, String name, String current) {
        String value = requested == null || requested.isBlank()
                ? (current == null || current.isBlank() ? SlugUtils.from(name) : current)
                : requested;
        return SlugUtils.requireValid(value, "Media category slug");
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    public void delete(Long id) {
        long count = mediaMapper.selectCount(
            new LambdaQueryWrapper<Media>().eq(Media::getCategoryId, id));
        if (count > 0) {
            throw new BlogException(422, "Cannot delete category that contains images");
        }
        mediaCategoryMapper.deleteById(id);
    }
}
