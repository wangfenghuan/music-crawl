package com.wfh.music.music.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.options.WaitUntilState;
import com.wfh.music.music.model.dto.MusicInfo;
import com.wfh.music.music.util.AntiCrawlUtils;
import com.wfh.music.music.util.PlaywrightManager;
import com.microsoft.playwright.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlaywrightService {

    private static final int API_RESPONSE_WAIT_TIME = 10;
    private static final int API_RESPONSE_WAIT_INTERVAL = 500;
    private static final String JSON_NULL = "null";
    private static final String RESPONSE_CODE = "code";
    private static final String RESPONSE_DATA = "data";
    private static final String RESPONSE_URL = "url";
    private static final String RESPONSE_MSG = "msg";
    private static final String PLAY_URL_SCRIPT = """
        (playId) => {
            window.apiResponse = null;
            window.apiError = null;
            console.log('请求播放API，playId:', playId);

            // 创建 form-urlencoded 格式的数据
            const formData = new URLSearchParams();
            formData.append('id', playId);

            // 获取页面 cookies
            const cookies = document.cookie;
            console.log('Cookies:', cookies);

            fetch('/api/play-url', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                    'X-Requested-With': 'XMLHttpRequest',
                    'Accept': 'application/json, text/javascript, */*; q=0.01',
                    'Accept-Language': 'zh-CN,zh-Hans;q=0.9',
                    'Accept-Encoding': 'gzip, deflate, br',
                    'Origin': window.location.origin,
                    'Referer': window.location.href
                },
                body: formData,
                credentials: 'include'  // 包含 cookies
            })
            .then(response => response.json())
            .then(data => {
                console.log('API响应:', data);
                window.apiResponse = data;
            })
            .catch(error => {
                console.error('API错误:', error);
                window.apiError = error.message;
            });
        }
        """;


    private final PlaywrightManager playwrightManager;
    private final ObjectMapper objectMapper;

    private static final Pattern PLAY_ID_PATTERN = Pattern.compile("play_id\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern ALT_PLAY_ID_PATTERN = Pattern.compile("['\"]play_id['\"]\\s*:\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern DATA_PLAY_ID_PATTERN = Pattern.compile("data-play_id=['\"]([^'\"]+)['\"]");
    private static final Pattern MP3_URL_PATTERN = Pattern.compile("mp3_url\\s*=\\s*['\"](https?://[^'\"]+\\.mp3[^'\"]*)['\"]");

    public MusicInfo getPlayUrl(MusicInfo musicInfo) {
        if (musicInfo == null || musicInfo.getDetailPageUrl() == null) {
            throw new IllegalArgumentException("歌曲详情页链接不能为空");
        }

        log.debug("获取播放链接: {}", musicInfo.getDetailPageUrl());

        Page page = null;
        try {
            page = playwrightManager.getPage();

            String playId = extractPlayIdFromPage(page, musicInfo.getDetailPageUrl());

            if (playId != null) {
                String playUrl = fetchPlayUrl(page, playId);
                if (StringUtils.isNotBlank(playUrl)) {
                    musicInfo.setPlayUrl(playUrl);
                }
            }

            // 提取歌词
            String lyrics = extractLyricsFromPage(page);
            if (StringUtils.isNotBlank(lyrics)) {
                musicInfo.setLyrics(lyrics);
            }

            if (StringUtils.isBlank(musicInfo.getPlayUrl())) {
                throw new RuntimeException("无法获取到有效的播放链接");
            }

            return musicInfo;
        } catch (Exception e) {
            log.error("获取播放链接失败: {}", e.getMessage(), e);
            throw new RuntimeException("获取播放链接失败: " + e.getMessage(), e);
        } finally {
            if (page != null) {
                playwrightManager.closePage(page);
            }
        }
    }

    private String extractPlayIdFromPage(Page page, String detailPageUrl) {
        page.navigate(detailPageUrl, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
        AntiCrawlUtils.smartDelay();

        // 从JavaScript环境获取play_id
        String playId = null;
        try {
            // 等待play_id变量可用（不使用复杂参数）
            page.waitForFunction("window.play_id !== undefined && window.play_id !== null", new Page.WaitForFunctionOptions().setTimeout(2000));

            playId = (String) page.evaluate("() => window.play_id");
            log.trace("从window.play_id获取: {}", playId);
        } catch (Exception e) {
            log.trace("window.play_id获取失败: {}", e.getMessage());
        }

        if (playId == null) {
            String pageContent = page.content();
            playId = extractPlayId(pageContent);
            log.trace("从页面提取play_id: {}", playId);
        }

        return playId;
    }

    private String fetchPlayUrl(Page page, String playId) throws Exception {
        // 获取所有 cookies
        String cookieString = page.context().cookies().stream()
            .map(cookie -> cookie.name + "=" + cookie.value)
            .reduce((a, b) -> a + "; " + b)
            .orElse("");

        // 直接使用 Java HttpClient 发送请求
        String apiUrl = "https://www.gequbao.net/api/play-url";

        // 创建 form-urlencoded 请求体
        String requestBody = "id=" + java.net.URLEncoder.encode(playId, "UTF-8");

        // 构建 Referer（模仿真实的搜索页面）
        String currentUrl = page.url();
        String songId = "";
        if (currentUrl.contains("music/")) {
            songId = currentUrl.substring(currentUrl.lastIndexOf("/") + 1);
        }
        String referer = "https://www.gequbao.net/search_music?song_id=" + songId + "&kwd=test";

        // 发送请求
        String response = Jsoup.connect(apiUrl)
            .method(org.jsoup.Connection.Method.POST)
            .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .header("Accept-Language", "zh-CN,zh-Hans;q=0.9")
            .header("Origin", "https://www.gequbao.net")
            .header("Referer", referer)
            .header("User-Agent", page.evaluate("() => navigator.userAgent").toString())
            .header("Cookie", cookieString)
            .requestBody(requestBody)
            .ignoreContentType(true)
            .timeout(30000)
            .execute()
            .body();

        log.trace("API响应: {}", response);

        // 解析响应
        if (StringUtils.isNotBlank(response)) {
            return parseApiResponse(response);
        } else {
            throw new RuntimeException("API响应为空");
        }
    }

    private void waitForApiResponse(Page page) throws InterruptedException {
        for (int i = 0; i < API_RESPONSE_WAIT_TIME; i++) {
            Boolean apiResponseReady = (Boolean) page.evaluate("() => window.apiResponse !== null || window.apiError !== null");
            if (apiResponseReady != null && apiResponseReady) {
                return;
            }
            Thread.sleep(API_RESPONSE_WAIT_INTERVAL);
        }
    }

    private String parseApiResponse(String apiResponseStr) {
        try {
            JsonNode responseData = objectMapper.readTree(apiResponseStr);

            if (responseData.has(RESPONSE_CODE) && responseData.get(RESPONSE_CODE).asInt() == 1) {
                JsonNode data = responseData.get(RESPONSE_DATA);
                String playUrl = data.get(RESPONSE_URL).asText();

                if (StringUtils.isNotBlank(playUrl)) {
                    log.debug("获取播放链接成功");
                    return playUrl;
                } else {
                    throw new RuntimeException("播放链接为空");
                }
            } else {
                String errorMsg = "获取播放链接失败";
                if (responseData.has(RESPONSE_MSG)) {
                    errorMsg = responseData.get(RESPONSE_MSG).asText();
                }
                throw new RuntimeException(errorMsg);
            }
        } catch (Exception e) {
            throw new RuntimeException("解析API响应失败: " + e.getMessage(), e);
        }
    }

    private String extractPlayUrlFromPage(Page page) {
        log.info("等待API响应超时，尝试从页面元素获取...");
        try {
            String aPlayerScript = findScriptWithMp3Url(page);
            if (aPlayerScript != null) {
                Matcher matcher = MP3_URL_PATTERN.matcher(aPlayerScript);
                if (matcher.find()) {
                    String playUrl = matcher.group(1);
                    log.info("从页面脚本中获取到播放链接: {}", playUrl);
                    return playUrl;
                }
            }
        } catch (Exception e) {
            log.warn("无法从页面元素获取播放链接: {}", e.getMessage());
        }
        return null;
    }

    private String findScriptWithMp3Url(Page page) {
        return (String) page.evaluate("""
            () => {
                const scriptTags = document.getElementsByTagName('script');
                for (let script of scriptTags) {
                    const content = script.textContent;
                    if (content.includes('mp3_url') && content.includes('api/play-url')) {
                        return content;
                    }
                }
                return null;
            }
            """);
    }

    private String extractPlayId(String pageContent) {
        Matcher matcher = PLAY_ID_PATTERN.matcher(pageContent);
        if (matcher.find()) {
            return matcher.group(1);
        }

        matcher = ALT_PLAY_ID_PATTERN.matcher(pageContent);
        if (matcher.find()) {
            return matcher.group(1);
        }

        matcher = DATA_PLAY_ID_PATTERN.matcher(pageContent);
        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    private String extractLyricsFromPage(Page page) {
        try {
            // 等待歌词元素加载
            page.waitForSelector("#content-lrc", new Page.WaitForSelectorOptions().setTimeout(3000));

            // 使用 JavaScript 从页面中提取歌词
            String lyrics = (String) page.evaluate("() => {\n" +
                "    const lyricsElement = document.querySelector('#content-lrc');\n" +
                "    if (!lyricsElement) {\n" +
                "        console.log('未找到歌词元素');\n" +
                "        return null;\n" +
                "    }\n" +
                "\n" +
                "    // 获取歌词文本（包括所有子元素的文本）\n" +
                "    const text = lyricsElement.textContent;\n" +
                "    if (!text || text.trim().length === 0) {\n" +
                "        console.log('歌词内容为空');\n" +
                "        return null;\n" +
                "    }\n" +
                "\n" +
                "    // 清理多余的空白字符\n" +
                "    const cleaned = text.trim()\n" +
                "        .replace(/\\s+/g, ' ')\n" +
                "        .replace(/\\s*\\[\\s*/g, '[')\n" +
                "        .replace(/\\s*\\]\\s*/g, '] ');\n" +
                "\n" +
                "    console.log('成功提取歌词:', cleaned.substring(0, 100) + '...');\n" +
                "    return cleaned;\n" +
                "}\n");

            return StringUtils.isNotBlank(lyrics) ? lyrics : null;
        } catch (Exception e) {
            log.debug("提取歌词失败: {}", e.getMessage());
            return null;
        }
    }
}
