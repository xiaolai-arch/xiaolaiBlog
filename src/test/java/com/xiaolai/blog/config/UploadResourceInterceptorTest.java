package com.xiaolai.blog.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UploadResourceInterceptorTest {

    private final UploadResourceInterceptor interceptor = new UploadResourceInterceptor();

    @Test
    void allowsPublicMediaTypes() throws Exception {
        for (String path : new String[]{"/uploads/2026/12/photo.jpg", "/uploads/2026/12/song.mp3", "/uploads/2026/12/clip.webm"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertTrue(interceptor.preHandle(request(path), response, new Object()));
            assertTrue(response.getErrorMessage() == null);
        }
    }

    @Test
    void refusesLegacyDocumentsAndExtensionlessFiles() throws Exception {
        for (String path : new String[]{"/uploads/legacy/notes.txt", "/uploads/legacy/archive.zip", "/uploads/legacy/secret"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertFalse(interceptor.preHandle(request(path), response, new Object()));
            assertTrue(response.getStatus() == 404);
        }
    }

    private MockHttpServletRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        return request;
    }
}
