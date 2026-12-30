package com.xiaolai.blog.controller.admin;

import com.xiaolai.blog.mapper.SiteConfigMapper;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SiteConfigControllerTest {

    @Test
    void rejectsTheWholePayloadBeforeWritingAnyConfig() {
        SiteConfigMapper mapper = mock(SiteConfigMapper.class);
        SiteConfigController controller = new SiteConfigController(mapper);
        LinkedHashMap<String, String> payload = new LinkedHashMap<>();
        payload.put("site_title", "New title");
        payload.put("database_password", "must never be accepted");

        var result = controller.updateConfig(payload);

        assertThat(result.getCode()).isEqualTo(422);
        verify(mapper, never()).selectOne(org.mockito.ArgumentMatchers.any());
        verify(mapper, never()).insert(org.mockito.ArgumentMatchers.any());
        verify(mapper, never()).updateById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void batchUpdateIsTransactional() throws Exception {
        assertThat(SiteConfigController.class
                .getMethod("updateConfig", java.util.Map.class)
                .isAnnotationPresent(Transactional.class)).isTrue();
    }
}
