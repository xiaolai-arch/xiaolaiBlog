package com.xiaolai.blog.controller.front;

import com.xiaolai.blog.common.response.Result;
import com.xiaolai.blog.service.ActivityCache;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GitHub 年度贡献热力图数据源。
 * 服务器侧抓取 github.com/users/{user}/contributions 页面并解析每日贡献次数，
 * 内存缓存 3 小时（失败短缓存 10 分钟），前端不直连 GitHub。
 */
@RestController("frontGithubActivityController")
@RequestMapping("/api/v1/github")
public class GithubActivityController {

    private static final Pattern DAY_RE = Pattern.compile(
            "<td[^>]*?\\bdata-date=\"(\\d{4}-\\d{2}-\\d{2})\"[^>]*?>",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern LEVEL_RE = Pattern.compile("\\bdata-level=\"(\\d+)\"");
    private static final Pattern ID_RE = Pattern.compile("\\bid=\"([^\"]+)\"");
    private static final Pattern TIP_RE = Pattern.compile(
            "<tool-tip[^>]*\\bfor=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</tool-tip>",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIP_COUNT_RE = Pattern.compile("([\\d,]+)\\s+contributions?",
            Pattern.CASE_INSENSITIVE);
    private static final String UA =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126 Safari/537.36";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ActivityCache cache;

    public GithubActivityController(ActivityCache cache) { this.cache = cache; }

    public record DayData(String date, int count, int level) {}

    @GetMapping("/contributions")
    public Result<List<DayData>> contributions(
            @RequestParam(value = "user", defaultValue = "xiaolai-arch") String user) {
        if (!validUser(user)) return Result.badRequest("Invalid user");
        return cache.get("github:" + user, () -> loadDisk(user), () -> {
            List<DayData> days = fetchWithRetry(user);
            saveDisk(user, days);
            return days;
        });
    }

    private boolean validUser(String user) {
        return user != null && user.matches("[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?");
    }

    /** Two bounded attempts, shared by concurrent callers through ActivityCache. */
    private List<DayData> fetchWithRetry(String key) throws Exception {
        IllegalStateException last = null;
        for (int i = 0; i < 2; i++) {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://github.com/users/" + key + "/contributions"))
                        .header("User-Agent", UA)
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .timeout(Duration.ofSeconds(8))
                        .GET()
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) throw new IllegalStateException("GitHub HTTP " + resp.statusCode());

                List<DayData> days = parse(resp.body());
                if (days.isEmpty()) throw new IllegalStateException("No contribution cells parsed");
                return days;
            } catch (Exception e) {
                last = new IllegalStateException(e.getMessage(), e);
                if (e instanceof InterruptedException) { Thread.currentThread().interrupt(); throw e; }
            }
        }
        throw last;
    }

    /** 磁盘缓存（随 jar 工作目录），格式 [{"date":"..","count":n,"level":n}, ..] */
    private java.nio.file.Path diskFile(String key) {
        return java.nio.file.Paths.get("github-cache-" + key + ".json");
    }

    private void saveDisk(String key, List<DayData> days) {
        if (!key.equals("xiaolai-arch")) return;
        try {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < days.size(); i++) {
                DayData d = days.get(i);
                if (i > 0) sb.append(',');
                sb.append("{\"date\":\"").append(d.date())
                        .append("\",\"count\":").append(d.count())
                        .append(",\"level\":").append(d.level()).append('}');
            }
            sb.append(']');
            java.nio.file.Files.writeString(diskFile(key), sb.toString());
        } catch (Exception ignored) {}
    }

    private List<DayData> loadDisk(String key) {
        if (!key.equals("xiaolai-arch")) return List.of();
        try {
            String s = java.nio.file.Files.readString(diskFile(key));
            List<DayData> days = new ArrayList<>();
            Matcher m = Pattern.compile("\\{\"date\":\"([\\d-]+)\",\"count\":(\\d+),\"level\":(\\d+)\\}").matcher(s);
            while (m.find()) {
                days.add(new DayData(m.group(1), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))));
            }
            return days;
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 解析贡献页：日历格子是 <td data-date data-level id="contribution-day-component-..">，
     * 贡献次数在同 id 的 <tool-tip> 文案里（"N contributions on ..." / "No contributions on ..."）。
     * level 直接用 GitHub 自己算好的 0-4 档。
     */
    static List<DayData> parse(String html) {
        Map<String, Integer> tipCounts = new java.util.HashMap<>();
        Matcher tips = TIP_RE.matcher(html);
        while (tips.find()) {
            Matcher c = TIP_COUNT_RE.matcher(tips.group(2));
            tipCounts.put(tips.group(1), c.find()
                    ? Integer.parseInt(c.group(1).replace(",", ""))
                    : 0);
        }

        // 主日历格子带 aria-describedby；页面内嵌的多年份迷你月历是模板格子。
        // 优先采信主日历数据，最终按日期排序输出。
        java.util.TreeMap<String, DayData> byDate = new java.util.TreeMap<>();
        Matcher m = DAY_RE.matcher(html);
        while (m.find()) {
            String tag = m.group();
            int level = 0;
            Matcher lv = LEVEL_RE.matcher(tag);
            if (lv.find()) level = Math.min(4, Math.max(0, Integer.parseInt(lv.group(1))));
            int count = 0;
            Matcher id = ID_RE.matcher(tag);
            if (id.find()) count = tipCounts.getOrDefault(id.group(1), 0);
            DayData nd = new DayData(m.group(1), count, level);
            DayData prev = byDate.get(m.group(1));
            if (prev == null || tag.contains("aria-describedby")) {
                byDate.put(m.group(1), nd);
            }
        }
        return new ArrayList<>(byDate.values());
    }
}
