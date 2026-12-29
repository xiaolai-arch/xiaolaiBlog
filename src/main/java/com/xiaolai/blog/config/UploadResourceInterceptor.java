package com.xiaolai.blog.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Locale;
import java.util.Set;

/**
 * Keeps legacy files in the upload directory from becoming arbitrary static
 * downloads. New uploads are validated separately, but old deployments may
 * still contain documents or files with misleading extensions.
 */
final class UploadResourceInterceptor implements HandlerInterceptor {

    private static final Set<String> PUBLIC_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp",
            "mp3", "m4a", "aac", "flac", "wav", "ogg",
            "mp4", "webm"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String uri = request.getRequestURI();
        int slash = uri.lastIndexOf('/');
        String name = slash >= 0 ? uri.substring(slash + 1) : uri;
        int dot = name.lastIndexOf('.');
        String extension = dot > 0 && dot < name.length() - 1
                ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!PUBLIC_EXTENSIONS.contains(extension)) {
            response.sendError(HttpStatus.NOT_FOUND.value());
            return false;
        }
        return true;
    }
}
