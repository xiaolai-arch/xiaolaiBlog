package com.xiaolai.blog.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UploadSecurityTest {

    @Test
    void acceptsMatchingRasterSignatureAndRejectsExtensionSpoofing() {
        var valid = new MockMultipartFile("file", "photo.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});
        assertThat(UploadSecurity.validateImage(valid, "png", Set.of("png"), 1024)).isNull();

        var spoofed = new MockMultipartFile("file", "photo.png", "image/png", "plain text".getBytes());
        assertThat(UploadSecurity.validateImage(spoofed, "png", Set.of("png"), 1024)).isNotNull();
    }

    @Test
    void refusesPathTraversalWhenDeletingAnUpload() {
        assertThat(UploadSecurity.resolveUploadPath("/srv/blog/uploads", "/uploads/2026/ok.jpg"))
                .isEqualTo(java.nio.file.Path.of("/srv/blog/uploads/2026/ok.jpg"));
        assertThat(UploadSecurity.resolveUploadPath("/srv/blog/uploads", "/uploads/../../etc/passwd"))
                .isNull();
    }
}
