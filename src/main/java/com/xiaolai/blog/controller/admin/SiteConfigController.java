package com.xiaolai.blog.controller.admin;

import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.entity.SiteConfig;
import com.xiaolai.blog.mapper.SiteConfigMapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController("adminSiteConfigController")
@RequestMapping("/api/v1/admin/config")
public class SiteConfigController {

    private static final int MAX_VALUE_LENGTH = 60_000;

    private final SiteConfigMapper siteConfigMapper;

    public SiteConfigController(SiteConfigMapper siteConfigMapper) {
        this.siteConfigMapper = siteConfigMapper;
    }

    @GetMapping
    public Result<Map<String, String>> getConfig() {
        List<SiteConfig> configs = siteConfigMapper.selectAll();
        Map<String, String> map = new HashMap<>();
        for (SiteConfig config : configs) {
            map.put(config.getConfigKey(), config.getConfigValue());
        }
        return Result.success(map);
    }

    @PutMapping
    @Transactional
    public Result<Void> updateConfig(@RequestBody Map<String, String> configMap) {
        if (configMap == null || configMap.isEmpty()) {
            return Result.badRequest("配置不能为空");
        }
        for (Map.Entry<String, String> entry : configMap.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue() == null ? "" : entry.getValue();
            if (!isAllowedKey(key)) {
                return Result.badRequest("不允许的配置项: " + key);
            }
            if (value.length() > MAX_VALUE_LENGTH) {
                return Result.badRequest("配置值过长: " + key);
            }
        }
        // Validate the complete request before changing any row, so one bad key
        // cannot leave a partially applied settings update behind.
        for (Map.Entry<String, String> entry : configMap.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue() == null ? "" : entry.getValue();
            SiteConfig config = siteConfigMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SiteConfig>()
                            .eq(SiteConfig::getConfigKey, key));
            if (config != null) {
                config.setConfigValue(value);
                siteConfigMapper.updateById(config);
            } else {
                config = new SiteConfig();
                config.setConfigKey(key);
                config.setConfigValue(value);
                siteConfigMapper.insert(config);
            }
        }
        return Result.success();
    }

    private boolean isAllowedKey(String key) {
        return key != null && key.matches("(?:site_|social_|seo_|about_)[a-z0-9_]+|announcement|copyright");
    }
}
