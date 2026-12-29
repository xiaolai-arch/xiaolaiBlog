package com.xiaolai.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.common.security.UploadSecurity;
import com.xiaolai.blog.entity.Music;
import com.xiaolai.blog.mapper.MusicMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/music")
public class MusicAdminController {

    private static final long MAX_AUDIO_SIZE = 30L * 1024 * 1024;
    private static final long MAX_COVER_SIZE = 10L * 1024 * 1024;
    private static final List<String> AUDIO_EXTS = List.of("mp3", "m4a", "aac", "flac", "wav", "ogg");
    private static final List<String> COVER_EXTS = List.of("jpg", "jpeg", "png", "gif", "webp");

    private final MusicMapper musicMapper;

    @Value("${upload.path:./uploads}")
    private String uploadPath;

    public MusicAdminController(MusicMapper musicMapper) {
        this.musicMapper = musicMapper;
    }

    @PostMapping("/upload")
    public Result<Music> upload(@RequestParam("audio") MultipartFile audio,
                                @RequestParam(value = "cover", required = false) MultipartFile cover,
                                @RequestParam("title") String title,
                                @RequestParam(value = "artist", required = false) String artist,
                                @RequestParam(value = "album", required = false) String album,
                                @RequestParam(value = "lyrics", required = false) String lyrics,
                                @RequestParam(value = "duration", required = false) Integer duration) {
        String audioExt = UploadSecurity.extensionOf(audio.getOriginalFilename());
        String audioValidation = UploadSecurity.validateAudio(audio, audioExt, Set.copyOf(AUDIO_EXTS), MAX_AUDIO_SIZE);
        if (audioValidation != null) return Result.badRequest(audioValidation);

        String coverExt = null;
        if (cover != null && !cover.isEmpty()) {
            coverExt = UploadSecurity.extensionOf(cover.getOriginalFilename());
            String coverValidation = UploadSecurity.validateImage(cover, coverExt, Set.copyOf(COVER_EXTS), MAX_COVER_SIZE);
            if (coverValidation != null) return Result.badRequest(coverValidation);
        }

        String audioUrl = null;
        String coverUrl = null;
        try {
            String datePath = LocalDate.now().toString().replace("-", "/");
            Music music = new Music();
            music.setTitle(title);
            music.setArtist(artist);
            music.setAlbum(album);
            music.setLyrics(lyrics);
            music.setDuration(duration);
            music.setFileSize(audio.getSize());
            audioUrl = saveFile(audio, datePath, audioExt);
            music.setAudioUrl(audioUrl);

            if (cover != null && !cover.isEmpty()) {
                coverUrl = saveFile(cover, datePath, coverExt);
                music.setCoverUrl(coverUrl);
            }

            musicMapper.insert(music);
            return Result.success(music);
        } catch (IOException e) {
            deleteFileQuietly(audioUrl);
            deleteFileQuietly(coverUrl);
            return Result.error(500, "音乐上传失败: " + e.getMessage());
        } catch (RuntimeException e) {
            deleteFileQuietly(audioUrl);
            deleteFileQuietly(coverUrl);
            throw e;
        }
    }

    @GetMapping
    public Result<List<Music>> list() {
        return Result.success(musicMapper.selectList(
                new LambdaQueryWrapper<Music>().orderByDesc(Music::getId)));
    }

    @PutMapping("/{id}")
    public Result<Music> update(@PathVariable Long id, @RequestBody Music update) {
        Music music = musicMapper.selectById(id);
        if (music == null) return Result.error(404, "音乐不存在");
        music.setTitle(update.getTitle());
        music.setArtist(update.getArtist());
        music.setAlbum(update.getAlbum());
        music.setLyrics(update.getLyrics());
        musicMapper.updateById(music);
        return Result.success(music);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Music music = musicMapper.selectById(id);
        if (music != null) {
            deleteFileQuietly(music.getAudioUrl());
            deleteFileQuietly(music.getCoverUrl());
            musicMapper.deleteById(id);
        }
        return Result.success();
    }

    private String saveFile(MultipartFile file, String datePath, String ext) throws IOException {
        Path targetDir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(datePath);
        Files.createDirectories(targetDir);
        String storedName = UUID.randomUUID() + "." + ext;
        Path targetPath = targetDir.resolve(storedName);
        file.transferTo(targetPath.toFile());
        return "/uploads/" + datePath + "/" + storedName;
    }

    private void deleteFileQuietly(String url) {
        if (url == null || !url.startsWith("/uploads/")) return;
        Path p = UploadSecurity.resolveUploadPath(uploadPath, url);
        if (p == null) return;
        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
    }

    private String extOf(String name) {
        return UploadSecurity.extensionOf(name);
    }
}
