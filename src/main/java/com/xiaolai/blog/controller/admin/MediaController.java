package com.xiaolai.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaolai.blog.common.exception.BlogException;
import com.xiaolai.blog.common.response.PageResult;
import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.common.security.UploadSecurity;
import com.xiaolai.blog.dto.MediaUpdateDTO;
import com.xiaolai.blog.dto.MediaUploadDTO;
import com.xiaolai.blog.entity.Media;
import com.xiaolai.blog.mapper.MediaCategoryMapper;
import com.xiaolai.blog.mapper.MediaMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/files")
public class MediaController {

    private final MediaMapper mediaMapper;
    private final MediaCategoryMapper mediaCategoryMapper;

    @Value("${upload.path:./uploads}")
    private String uploadPath;

    @Value("${upload.allowed-extensions:jpg,jpeg,png,gif}")
    private String allowedExtensions;

    public MediaController(MediaMapper mediaMapper, MediaCategoryMapper mediaCategoryMapper) {
        this.mediaMapper = mediaMapper;
        this.mediaCategoryMapper = mediaCategoryMapper;
    }

    @PostMapping("/upload")
    public Result<Media> upload(@RequestParam("file") MultipartFile file,
                                @Valid @ModelAttribute MediaUploadDTO metadata) {
        validateCategory(metadata.getCategoryId());
        String title = metadata.getTitle();
        Long categoryId = metadata.getCategoryId();
        String originalName = file.getOriginalFilename();
        String ext = UploadSecurity.extensionOf(originalName);
        Set<String> allowed = Arrays.stream(allowedExtensions.split(","))
                .map(String::trim).map(String::toLowerCase).filter(s -> !s.isBlank())
                .collect(Collectors.toSet());
        String validation = UploadSecurity.validateImage(file, ext, allowed, 10 * 1024 * 1024);
        if (validation != null) return Result.badRequest(validation);

        Path targetPath = null;
        try {
            String datePath = LocalDate.now().toString().replace("-", "/");
            String storedName = UUID.randomUUID() + "." + ext;
            Path targetDir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
            Files.createDirectories(targetDir);
            targetPath = targetDir.resolve(storedName);
            file.transferTo(targetPath.toFile());

            Media media = new Media();
            media.setOriginalName(originalName);
            media.setTitle(title);
            media.setCategoryId(categoryId);
            media.setStoredName(storedName);
            media.setUrl("/uploads/" + datePath + "/" + storedName);
            media.setPath(targetPath.toString());
            media.setType(file.getContentType());
            media.setSize(file.getSize());
            mediaMapper.insert(media);

            return Result.success(media);
        } catch (IOException e) {
            deleteQuietly(targetPath);
            return Result.error(500, "File upload failed: " + e.getMessage());
        } catch (RuntimeException e) {
            deleteQuietly(targetPath);
            throw e;
        }
    }

    @GetMapping
    public Result<PageResult<Media>> list(
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        validatePagination(page, size);
        LambdaQueryWrapper<Media> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            wrapper.eq(Media::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Media::getCreateTime);
        Page<Media> result = mediaMapper.selectPage(new Page<>(page, size), wrapper);
        return Result.success(PageResult.of(result.getTotal(), page, size, result.getRecords()));
    }

    @PutMapping("/{id}")
    public Result<Media> update(@PathVariable Long id, @Valid @RequestBody MediaUpdateDTO update) {
        Media media = mediaMapper.selectById(id);
        if (media == null) return Result.error(404, "File not found");
        validateCategory(update.getCategoryId());
        media.setTitle(update.getTitle());
        media.setCategoryId(update.getCategoryId());
        mediaMapper.updateById(media);
        return Result.success(media);
    }

    private void validateCategory(Long categoryId) {
        if (categoryId != null && mediaCategoryMapper.selectById(categoryId) == null) {
            throw new BlogException(422, "Media category not found");
        }
    }

    private void validatePagination(int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BlogException(422, "page must be positive and size must be between 1 and 100");
        }
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Media media = mediaMapper.selectById(id);
        if (media != null) {
            Path storedPath = UploadSecurity.resolveUploadPath(uploadPath, media.getUrl());
            try { if (storedPath != null) Files.deleteIfExists(storedPath); } catch (IOException ignored) {}
            mediaMapper.deleteById(id);
        }
        return Result.success();
    }

    private void deleteQuietly(Path path) {
        if (path == null) return;
        try { Files.deleteIfExists(path); } catch (IOException ignored) {}
    }
}
