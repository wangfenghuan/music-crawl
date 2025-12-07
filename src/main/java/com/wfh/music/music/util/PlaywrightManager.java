package com.wfh.music.music.util;

import com.microsoft.playwright.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * @author fenghuanwang
 */
@Slf4j
@Component
public class PlaywrightManager {

    private Playwright playwright;
    private Browser browser;
    private ThreadLocal<BrowserContext> contextHolder = new ThreadLocal<>();
    private ThreadLocal<Page> pageHolder = new ThreadLocal<>();

    @PostConstruct
    public void init() {
        log.info("初始化Playwright浏览器实例池...");
        try {
            playwright = Playwright.create();

            BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                    .setHeadless(true)
                    .setArgs(AntiCrawlUtils.getRealisticBrowserArgs());

            browser = playwright.chromium().launch(launchOptions);
            log.info("Playwright浏览器实例池初始化完成");
        } catch (Exception e) {
            log.error("初始化Playwright失败", e);
            throw new RuntimeException("Failed to initialize Playwright", e);
        }
    }

    public Page getPage() {
        Page page = pageHolder.get();
        if (page == null || page.isClosed()) {
            page = createNewPage();
            pageHolder.set(page);
        }
        return page;
    }

    private Page createNewPage() {
        BrowserContext context = contextHolder.get();
        if (context == null) {
            context = createNewContext();
            contextHolder.set(context);
        }

        Page page = context.newPage();

        // 资源拦截：阻止加载非必要资源
        page.route("**/*.{png,jpg,jpeg,gif,svg,ico,woff,woff2,ttf,otf,eot,css,mp4,webm}", route -> {
            log.trace("拦截资源: {}", route.request().url());
            route.abort();
        });

        page.setDefaultNavigationTimeout(30000);
        page.setDefaultTimeout(30000);

        return page;
    }

    private BrowserContext createNewContext() {
        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setUserAgent(AntiCrawlUtils.getRandomUserAgent())
                .setViewportSize(AntiCrawlUtils.getRandomViewportWidth(), AntiCrawlUtils.getRandomViewportHeight())
                .setLocale(AntiCrawlUtils.getRandomLanguage())
                .setDeviceScaleFactor(1)
                .setTimezoneId("Asia/Shanghai")
                .setPermissions(Arrays.asList("geolocation", "notifications"))
                .setExtraHTTPHeaders(AntiCrawlUtils.getRealisticHeaders());

        return browser.newContext(contextOptions);
    }

    public void closePage(Page page) {
        if (page != null && !page.isClosed()) {
            try {
                page.close();
            } catch (Exception e) {
                log.warn("关闭页面失败: {}", e.getMessage());
            }
        }
        pageHolder.remove();
    }

    public void closeContext(BrowserContext context) {
        if (context != null) {
            try {
                context.close();
            } catch (Exception e) {
                log.warn("关闭浏览器上下文失败: {}", e.getMessage());
            }
        }
        contextHolder.remove();
    }

    @PreDestroy
    public void cleanup() {
        log.info("清理Playwright浏览器实例池...");

        // 先尝试关闭所有活动的页面
        Page page = pageHolder.get();
        if (page != null && !page.isClosed()) {
            try {
                log.trace("关闭剩余页面...");
                page.close();
            } catch (Exception e) {
                log.warn("关闭页面失败: {}", e.getMessage());
            }
        }
        pageHolder.remove();

        // 尝试关闭浏览器上下文
        BrowserContext context = contextHolder.get();
        if (context != null) {
            try {
                log.trace("关闭浏览器上下文...");
                context.close();
            } catch (Exception e) {
                log.warn("关闭浏览器上下文失败: {}", e.getMessage());
            }
        }
        contextHolder.remove();

        // 最后关闭浏览器和 playwright
        if (browser != null && browser.isConnected()) {
            try {
                log.trace("关闭浏览器...");
                browser.close();
            } catch (Exception e) {
                log.warn("关闭浏览器失败: {}", e.getMessage());
            }
        }

        if (playwright != null) {
            try {
                log.trace("关闭Playwright...");
                playwright.close();
            } catch (Exception e) {
                log.warn("关闭Playwright失败: {}", e.getMessage());
            }
        }

        log.info("Playwright清理完成");
    }
}
