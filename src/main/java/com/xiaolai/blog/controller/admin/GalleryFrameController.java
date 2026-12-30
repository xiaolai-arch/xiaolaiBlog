package com.xiaolai.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.common.security.UploadSecurity;
import com.xiaolai.blog.entity.GalleryFrame;
import com.xiaolai.blog.mapper.GalleryFrameMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 画廊画框映射管理：按画框 id 覆盖式保存（请求里没带的映射会被删除，
 * 即清空某个画框 = 不传它），前台未配置的画框沿用自动填充。
 */
@RestController("adminGalleryFrameController")
@RequestMapping("/api/v1/admin/gallery-frames")
public class GalleryFrameController {

    private static final Pattern FRAME_ID = Pattern.compile("(?:left|back|right|front)-[1-3]");

    private final GalleryFrameMapper galleryFrameMapper;

    @Value("${upload.path:./uploads}")
    private String uploadPath;

    public GalleryFrameController(GalleryFrameMapper galleryFrameMapper) {
        this.galleryFrameMapper = galleryFrameMapper;
    }

    /**
     * 裁剪结果上传：存到 uploads 但不进 media 表——画框挂画是策展素材，
     * 不应混进媒体库列表与胶片页。返回可直接用于映射的 URL。
     */
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        String ext = UploadSecurity.extensionOf(file.getOriginalFilename());
        String validation = UploadSecurity.validateImage(file, ext,
                Set.of("jpg", "jpeg", "png", "webp"), 10 * 1024 * 1024);
        if (validation != null) return Result.badRequest(validation);
        Path target = null;
        try {
            String datePath = LocalDate.now().toString().replace("-", "/");
            String stored = "frame-" + UUID.randomUUID() + "." + ext;
            Path dir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
            Files.createDirectories(dir);
            target = dir.resolve(stored);
            file.transferTo(target.toFile());
            return Result.success("/uploads/" + datePath + "/" + stored);
        } catch (IOException e) {
            deleteQuietly(target);
            return Result.error(500, "Upload failed: " + e.getMessage());
        } catch (RuntimeException e) {
            deleteQuietly(target);
            throw e;
        }
    }

    @GetMapping
    public Result<List<GalleryFrame>> list() {
        return Result.success(galleryFrameMapper.selectAll());
    }

    @PutMapping
    @Transactional
    public Result<Void> save(@RequestBody List<GalleryFrame> frames) {
        if (frames == null) {
            return Result.badRequest("Invalid payload");
        }
        Set<String> incomingIds = new HashSet<>();
        for (GalleryFrame frame : frames) {
            if (frame == null || frame.getFrameId() == null || frame.getFrameId().isBlank()
                    || frame.getImageUrl() == null || frame.getImageUrl().isBlank()) {
                return Result.badRequest("Gallery frame id and image URL are required");
            }
            if (!FRAME_ID.matcher(frame.getFrameId()).matches()
                    || frame.getImageUrl().length() > 512
                    || UploadSecurity.resolveUploadPath(uploadPath, frame.getImageUrl()) == null) {
                return Result.badRequest("Invalid gallery frame mapping");
            }
            if (frame.getLabel() != null && frame.getLabel().length() > 255) {
                return Result.badRequest("Gallery frame label is too long");
            }
            if (!incomingIds.add(frame.getFrameId())) {
                return Result.badRequest("Duplicate gallery frame id");
            }
            GalleryFrame existing = galleryFrameMapper.selectOne(
                    new LambdaQueryWrapper<GalleryFrame>()
                            .eq(GalleryFrame::getFrameId, frame.getFrameId()));
            if (existing != null) {
                existing.setImageUrl(frame.getImageUrl());
                existing.setLabel(frame.getLabel());
                galleryFrameMapper.updateById(existing);
            } else {
                GalleryFrame next = new GalleryFrame();
                next.setFrameId(frame.getFrameId());
                next.setImageUrl(frame.getImageUrl());
                next.setLabel(frame.getLabel());
                galleryFrameMapper.insert(next);
            }
        }
        // 删除请求里没有的旧映射（清空 = 不传该画框）
        List<GalleryFrame> all = galleryFrameMapper.selectAll();
        for (GalleryFrame old : all) {
            if (!incomingIds.contains(old.getFrameId())) {
                galleryFrameMapper.deleteById(old.getId());
            }
        }
        return Result.success(null);
    }

    private void deleteQuietly(Path path) {
        if (path == null) return;
        try { Files.deleteIfExists(path); } catch (IOException ignored) {}
    }
}
