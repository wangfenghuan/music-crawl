package com.wfh.music.music.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomUtils;
import org.apache.commons.lang3.StringUtils;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Slf4j
public class AntiCrawlUtils {

    private static final List<String> USER_AGENTS = new ArrayList<>();

    static {
        // Chrome
        USER_AGENTS.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        USER_AGENTS.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36");
        USER_AGENTS.add("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        USER_AGENTS.add("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");

        // Firefox
        USER_AGENTS.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0");
        USER_AGENTS.add("Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:121.0) Gecko/20100101 Firefox/121.0");
        USER_AGENTS.add("Mozilla/5.0 (X11; Linux x86_64; rv:121.0) Gecko/20100101 Firefox/121.0");

        // Edge
        USER_AGENTS.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36 Edg/120.0.0.0");

        // Safari
        USER_AGENTS.add("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.2 Safari/605.1.15");
        USER_AGENTS.add("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36");
    }

    public static String getRandomUserAgent() {
        return USER_AGENTS.get(RandomUtils.nextInt(0, USER_AGENTS.size()));
    }

    public static Map<String, String> getRealisticHeaders() {
        Map<String, String> headers = new LinkedHashMap<>();

        headers.put("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8");
        headers.put("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8,en-US;q=0.7");
        headers.put("Accept-Encoding", "gzip, deflate, br");
        headers.put("Cache-Control", "max-age=0");
        headers.put("Connection", "keep-alive");
        headers.put("DNT", "1");
        headers.put("Upgrade-Insecure-Requests", "1");
        headers.put("Sec-Fetch-Dest", "document");
        headers.put("Sec-Fetch-Mode", "navigate");
        headers.put("Sec-Fetch-Site", "none");
        headers.put("Sec-Fetch-User", "?1");

        return headers;
    }

    public static Map<String, String> getRealisticAjaxHeaders(String referer) {
        Map<String, String> headers = new LinkedHashMap<>();

        headers.put("Accept", "application/json, text/javascript, */*; q=0.01");
        headers.put("Accept-Language", "zh-CN,zh-Hans;q=0.9");
        headers.put("Accept-Encoding", "gzip, deflate, br");
        headers.put("X-Requested-With", "XMLHttpRequest");
        headers.put("Origin", "https://www.gequbao.net");
        headers.put("Referer", referer != null ? referer : "https://www.gequbao.net/");
        headers.put("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
        headers.put("Connection", "keep-alive");
        headers.put("Sec-Fetch-Dest", "empty");
        headers.put("Sec-Fetch-Mode", "cors");
        headers.put("Sec-Fetch-Site", "same-origin");

        return headers;
    }

    public static void randomDelay(int minMs, int maxMs) {
        if (minMs >= maxMs) {
            log.warn("minMs should be less than maxMs");
            return;
        }
        int delay = RandomUtils.nextInt(minMs, maxMs);
        if (delay > 0) {
            log.debug("执行随机延迟: {}ms", delay);
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("延迟被中断", e);
            }
        }
    }

    public static void smartDelay() {
        randomDelay(100, 300);
    }

    public static void pageLoadDelay() {
        randomDelay(500, 1000);
    }

    public static void apiDelay() {
        randomDelay(50, 150);
    }

    public static String generateSignature(String... params) {
        if (params == null || params.length == 0) {
            throw new IllegalArgumentException("参数不能为空");
        }

        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            StringBuilder sb = new StringBuilder();
            for (String param : params) {
                if (StringUtils.isNotBlank(param)) {
                    sb.append(param);
                }
            }
            byte[] bytes = md.digest(sb.toString().getBytes());
            StringBuilder signature = new StringBuilder();
            for (byte b : bytes) {
                signature.append(String.format("%02x", b));
            }
            return signature.toString();
        } catch (NoSuchAlgorithmException e) {
            log.error("MD5算法不存在", e);
            throw new RuntimeException("签名生成失败", e);
        }
    }

    public static String getLocalIpAddress() {
        try {
            InetAddress localhost = InetAddress.getLocalHost();
            return localhost.getHostAddress();
        } catch (UnknownHostException e) {
            log.warn("无法获取本地IP地址", e);
        }

        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                Enumeration<InetAddress> inetAddresses = networkInterface.getInetAddresses();
                while (inetAddresses.hasMoreElements()) {
                    InetAddress inetAddress = inetAddresses.nextElement();
                    if (!inetAddress.isLoopbackAddress() && !inetAddress.isLinkLocalAddress()) {
                        String ip = inetAddress.getHostAddress();
                        if (ip.matches("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$")) {
                            return ip;
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("无法获取网络接口信息", e);
        }

        return "127.0.0.1";
    }

    public static String generateRequestId() {
        return System.currentTimeMillis() + "_" + RandomUtils.nextInt(1000, 9999);
    }

    public static String getMachineIdentifier() {
        try {
            String hostname = InetAddress.getLocalHost().getHostName();
            String macAddress = getMacAddress();
            if (StringUtils.isNotBlank(macAddress)) {
                return generateSignature(hostname, macAddress);
            }
            return generateSignature(hostname);
        } catch (Exception e) {
            log.warn("无法获取机器标识", e);
            return generateSignature("default", String.valueOf(System.currentTimeMillis()));
        }
    }

    public static List<String> getRealisticBrowserArgs() {
        List<String> args = new ArrayList<>();

        args.add("--no-sandbox");
        args.add("--disable-setuid-sandbox");
        args.add("--disable-dev-shm-usage");
        args.add("--disable-accelerated-2d-canvas");
        args.add("--no-first-run");
        args.add("--no-zygote");
        args.add("--disable-gpu");
        args.add("--disable-blink-features=AutomationControlled");
        args.add("--disable-features=VizDisplayCompositor");
        args.add("--disable-web-security");
        args.add("--disable-features=IsolateOrigins,site-per-process");
        args.add("--disable-site-isolation-trials");
        args.add("--disable-background-timer-throttling");
        args.add("--disable-backgrounding-occluded-windows");
        args.add("--disable-renderer-backgrounding");
        args.add("--disable-features=TranslateUI");
        args.add("--disable-ipc-flooding-protection");
        args.add("--password-store=basic");
        args.add("--use-mock-keychain");
        args.add("--force-webrtc-ip-handling-policy=default_public_interface_only");
        args.add("--metrics-recording-only");
        args.add("--disable-features=InterestFeedContentSuggestions");
        args.add("--enable-automation");
        args.add("--disable-hang-monitor");

        return args;
    }

    public static int getRandomViewportWidth() {
        // 常见屏幕宽度
        int[] widths = {1366, 1440, 1536, 1600, 1920, 2560};
        int index = RandomUtils.nextInt(0, widths.length);
        if (RandomUtils.nextBoolean() && index > 0) {
            // 偶尔返回随机宽度
            return widths[index] + (RandomUtils.nextInt(0, 200) - 100);
        }
        return widths[index];
    }

    public static int getRandomViewportHeight() {
        // 常见屏幕高度
        int[] heights = {768, 900, 1024, 1080, 1440, 1600};
        int index = RandomUtils.nextInt(0, heights.length);
        if (RandomUtils.nextBoolean() && index > 0) {
            // 偶尔返回随机高度
            return heights[index] + (RandomUtils.nextInt(0, 100) - 50);
        }
        return heights[index];
    }

    public static String getRandomPlatform() {
        String[] platforms = {"Win32", "Linux x86_64", "MacIntel"};
        return platforms[RandomUtils.nextInt(0, platforms.length)];
    }

    public static String getRandomLanguage() {
        return "zh-CN";
    }

    private static String getMacAddress() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                byte[] hardwareAddress = networkInterface.getHardwareAddress();
                if (hardwareAddress != null && hardwareAddress.length > 0) {
                    StringBuilder sb = new StringBuilder();
                    for (byte b : hardwareAddress) {
                        sb.append(String.format("%02X:", b));
                    }
                    return sb.substring(0, sb.length() - 1);
                }
            }
        } catch (Exception e) {
            log.warn("无法获取MAC地址", e);
        }
        return null;
    }
}
