package com.wfh.music.music.service;

import com.microsoft.playwright.options.WaitUntilState;
import com.wfh.music.music.model.dto.MusicInfo;
import com.wfh.music.music.util.AntiCrawlUtils;
import com.wfh.music.music.util.PlaywrightManager;
import com.microsoft.playwright.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * @author fenghuanwang
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrawlService {

    private static final String BASE_URL = "https://www.gequbao.net";
    private static final String SEARCH_URL = BASE_URL + "/s/";

    private final PlaywrightManager playwrightManager;

    public List<MusicInfo> searchSongs(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>();
        }

        log.debug("搜索: {}", keyword);
        return searchWithPlaywright(keyword);
    }

    /**
     * 使用 Jsoup 搜索（快速但可能被反爬）
     */
    private List<MusicInfo> searchWithJsoup(String keyword) {
        List<MusicInfo> musicList = new ArrayList<>();
        String encodedKeyword;

        try {
            encodedKeyword = URLEncoder.encode(keyword.trim(), "UTF-8");
            String searchUrl = SEARCH_URL + encodedKeyword;

            log.debug("使用 Jsoup 搜索歌曲，关键词: {}, URL: {}", keyword, searchUrl);

            AntiCrawlUtils.randomDelay(500, 1500);

            String userAgent = AntiCrawlUtils.getRandomUserAgent();

            Connection connection = Jsoup.connect(searchUrl)
                    .userAgent(userAgent)
                    .timeout(30000)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Accept-Encoding", "gzip, deflate, br")
                    .header("Referer", BASE_URL + "/")
                    .header("Origin", BASE_URL)
                    .header("Connection", "keep-alive")
                    .header("Upgrade-Insecure-Requests", "1")
                    .header("Cache-Control", "max-age=0");

            Document doc = connection.get();

            log.debug("Jsoup 成功获取页面，URL: {}, 标题: {}", doc.location(), doc.title());

            // 解析结果
            return parseSearchResults(doc, keyword);

        } catch (Exception e) {
            log.error("Jsoup 搜索失败: {}", e.getMessage(), e);
            throw new RuntimeException("搜索失败: " + e.getMessage(), e);
        }
    }

    /**
     * 使用 Playwright 搜索（可靠，自动处理 JS 和反爬）
     */
    private List<MusicInfo> searchWithPlaywright(String keyword) {
        log.debug("使用 Playwright 搜索");

        List<MusicInfo> musicList = new ArrayList<>();
        Page page = null;

        try {
            page = playwrightManager.getPage();

            // 移除首页访问，直接访问搜索页
            String encodedKeyword = URLEncoder.encode(keyword.trim(), "UTF-8");
            String searchUrl = SEARCH_URL + encodedKeyword;

            page.navigate(searchUrl, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

            // 智能等待：等待主要内容加载
            try {
                page.waitForSelector("div.row", new Page.WaitForSelectorOptions().setTimeout(3000));
            } catch (Exception e) {
                log.trace("等待超时");
            }

            // 可选滚动
            int scrollHeight = (int) page.evaluate("() => document.body.scrollHeight");
            if (scrollHeight > 2000) {
                page.evaluate("() => window.scrollTo(0, document.body.scrollHeight / 3)");
                AntiCrawlUtils.apiDelay();
            }

            // 获取页面HTML
            String pageContent = page.content();

            // 使用 Jsoup 解析HTML
            Document doc = Jsoup.parse(pageContent, page.url());

            // 解析结果
            musicList = parseSearchResults(doc, keyword);

            return musicList;
        } catch (Exception e) {
            log.error("搜索失败: {}", e.getMessage());
            throw new RuntimeException("搜索失败: " + e.getMessage(), e);
        } finally {
            // 只关闭页面，不关闭浏览器和上下文
            if (page != null) {
                playwrightManager.closePage(page);
            }
        }
    }

    /**
     * 解析搜索结果页面
     */
    private List<MusicInfo> parseSearchResults(Document doc, String keyword) {
        List<MusicInfo> musicList = new ArrayList<>();

        log.debug("开始解析搜索结果页面，URL: {}", doc.location());
        log.debug("页面标题: {}", doc.title());

        // 尝试多种选择器
        Elements allRows = doc.select("div.row");
        log.debug("页面中共有 {} 个 div.row 元素", allRows.size());

        if (allRows.isEmpty()) {
            log.debug("未找到 div.row 元素，尝试其他选择器...");
            allRows = doc.select("div.card, div.song-item, div.music-item, tr, li.list-item, div.media");
            log.debug("尝试备用选择器后找到 {} 个元素", allRows.size());
        }

        // 查找包含音乐链接的行
        Elements musicRows = new Elements();
        for (Element row : allRows) {
            if (row.selectFirst("a.music-link") != null ||
                row.selectFirst("a[href*=/music/]") != null ||
                row.selectFirst("a[href*=/song/]") != null) {
                musicRows.add(row);
            }
        }

        if (musicRows.isEmpty()) {
            log.debug("未找到明确的音乐链接，尝试从所有行中提取");
            // 尝试从所有行中提取链接
            for (Element row : allRows) {
                Elements links = row.select("a[href]");
                for (Element link : links) {
                    String href = link.attr("href");
                    if (StringUtils.isNotBlank(href) &&
                        (href.contains("/music/") || href.contains("/song/") || href.contains("id=") || href.contains("music"))) {
                        musicRows.add(row);
                        break;
                    }
                }
            }
        }

        log.debug("分析后找到 {} 个音乐行", musicRows.size());

        // 调试：打印匹配的HTML
        if (!musicRows.isEmpty() && musicRows.size() <= 5) {
            log.debug("前3个音乐行的HTML:");
            for (int i = 0; i < Math.min(3, musicRows.size()); i++) {
                String html = musicRows.get(i).outerHtml();
                log.debug("音乐行 {}: {}", i, html.substring(0, Math.min(300, html.length())));
            }
        }

        // 从音乐行中提取信息
        int count = 0;
        for (Element row : musicRows) {
            try {
                MusicInfo musicInfo = extractMusicInfo(row);
                if (musicInfo != null) {
                    musicList.add(musicInfo);
                    count++;
                    log.debug("解析到歌曲 {}: {} - {}", count, musicInfo.getTitle(), musicInfo.getSinger());
                }
            } catch (Exception e) {
                log.warn("解析音乐行失败: {}", e.getMessage());
            }

            if (count >= 50) {
                log.debug("已达到最大解析数量限制: 50");
                break;
            }
        }

        log.debug("解析完成，共找到 {} 首歌曲", musicList.size());
        return musicList;
    }

    /**
     * 从行元素中提取音乐信息
     */
    private MusicInfo extractMusicInfo(Element row) {
        try {
            // 尝试找到链接元素
            Element linkElement = null;
            String[] selectors = {
                "a.music-link",
                "a[href*=/music/]",
                "a[href*=/song/]",
                "a[href*=/play/]",
                "a[href]"
            };

            for (String selector : selectors) {
                linkElement = row.selectFirst(selector);
                if (linkElement != null) {
                    String href = linkElement.attr("href");
                    if (StringUtils.isNotBlank(href)) {
                        break;
                    }
                }
            }

            if (linkElement == null) {
                return null;
            }

            String redirectUrl = linkElement.attr("href");
            if (StringUtils.isBlank(redirectUrl)) {
                return null;
            }

            // 提取信息
            String songId = "";
            String title = "";
            String singer = "";

            // 从URL参数提取
            if (redirectUrl.contains("?")) {
                String queryString = redirectUrl.substring(redirectUrl.indexOf("?") + 1);
                String[] params = queryString.split("&");

                for (String param : params) {
                    String[] keyValue = param.split("=");
                    if (keyValue.length >= 2) {
                        String key = keyValue[0];
                        String value = "";
                        try {
                            value = java.net.URLDecoder.decode(keyValue[1], "UTF-8");
                        } catch (Exception e) {
                            value = keyValue[1];
                        }

                        if("song_id".equals(key))  {
                            songId = value;
                        }
                        else if ("title".equals(key)) {
                            title = value;
                        }
                        else if ("singer".equals(key)) {
                            singer = value;
                        }
                    }
                }
            }

            // 从页面元素提取
            if (StringUtils.isBlank(title)) {
                Element titleElement = row.selectFirst(".song-title, .music-title, .title, h5, h6");
                if (titleElement != null) {
                    title = StringUtils.trim(titleElement.text());
                } else {
                    title = StringUtils.trim(linkElement.text());
                }
            }

            if (StringUtils.isBlank(singer)) {
                Element singerElement = row.selectFirst(".artist, .singer, .author, .singer-name");
                if (singerElement != null) {
                    singer = StringUtils.trim(singerElement.text());
                }
            }

            // 构建完整URL
            if (!redirectUrl.startsWith("http")) {
                if (redirectUrl.startsWith("/")) {
                    redirectUrl = BASE_URL + redirectUrl;
                } else {
                    redirectUrl = BASE_URL + "/" + redirectUrl;
                }
            }

            // 设置默认值
            if (StringUtils.isBlank(title)) {
                title = "未知歌曲";
            }
            if (StringUtils.isBlank(singer)) {
                singer = "未知歌手";
            }

            return MusicInfo.builder()
                    .songId(songId)
                    .title(title)
                    .singer(singer)
                    .detailPageUrl(redirectUrl)
                    .build();

        } catch (Exception e) {
            log.warn("提取音乐信息失败: {}", e.getMessage());
            return null;
        }
    }
}
