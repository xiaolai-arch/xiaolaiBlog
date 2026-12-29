package com.xiaolai.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.common.security.UploadSecurity;
import com.xiaolai.blog.entity.Media;
import com.xiaolai.blog.mapper.MediaMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/files")
public class MediaController {

    private final MediaMapper mediaMapper;

    @Value("${upload.path:./uploads}")
    private String uploadPath;

    @Value("${upload.allowed-extensions:jpg,jpeg,png,gif}")
    private String allowedExtensions;

    public MediaController(MediaMapper mediaMapper) {
        this.mediaMapper = mediaMapper;
    }

    @PostMapping("/upload")
    public Result<Media> upload(@RequestParam("file") MultipartFile file,
                                @RequestParam(value = "title", required = false) String title,
                                @RequestParam(value = "categoryId", required = false) Long categoryId) {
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
    public Result<List<Media>> list(@RequestParam(value = "categoryId", required = false) Long categoryId) {
        LambdaQueryWrapper<Media> wrapper = new LambdaQueryWrapper<>();
        if (categoryId != null) {
            wrapper.eq(Media::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Media::getCreateTime);
        return Result.success(mediaMapper.selectList(wrapper));
    }

    @PutMapping("/{id}")
    public Result<Media> update(@PathVariable Long id, @RequestBody Media update) {
        Media media = mediaMapper.selectById(id);
        if (media == null) return Result.error(404, "File not found");
        media.setTitle(update.getTitle());
        media.setCategoryId(update.getCategoryId());
        mediaMapper.updateById(media);
        return Result.success(media);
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
