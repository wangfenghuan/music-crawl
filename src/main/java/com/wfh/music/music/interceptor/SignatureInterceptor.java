package com.wfh.music.music.interceptor;

import com.wfh.music.music.config.SignatureConfig;
import com.wfh.music.music.model.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

/**
 * @author fenghuanwang
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SignatureInterceptor implements HandlerInterceptor {

    private final SignatureConfig signatureConfig;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!signatureConfig.isEnabled()) {
            return true;
        }

        if ("GET".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 首先尝试 API Key 认证
        String apiKey = request.getHeader("X-API-Key");
        if (StringUtils.isNotBlank(apiKey)) {
            return validateApiKey(apiKey, response);
        }

        // 如果没有 API Key，则使用签名认证
        return validateSignature(request, response);
    }

    private boolean validateApiKey(String apiKey, HttpServletResponse response) throws IOException {
        if (!signatureConfig.getApiKey().equals(apiKey)) {
            log.warn("API Key验证失败 - 请求API Key: {}", apiKey);
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "无效的API Key");
            return false;
        }

        log.debug("API Key验证成功");
        return true;
    }

    private boolean validateSignature(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String timestamp = request.getHeader("X-Timestamp");
        String nonce = request.getHeader("X-Nonce");
        String signature = request.getHeader("X-Signature");
        String appKey = request.getHeader("X-App-Key");

        if (StringUtils.isAnyBlank(timestamp, nonce, signature, appKey)) {
            writeErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "缺少必要的签名认证参数");
            return false;
        }

        if (!appKey.equals(signatureConfig.getAppKey())) {
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "无效的AppKey");
            return false;
        }

        long currentTime = System.currentTimeMillis();
        long requestTime;
        try {
            requestTime = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            writeErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "无效的时间戳格式");
            return false;
        }

        long timeDiff = Math.abs(currentTime - requestTime);
        if (timeDiff > signatureConfig.getTimestampValidity()) {
            writeErrorResponse(response, HttpServletResponse.SC_BAD_REQUEST, "请求已过期");
            return false;
        }

        Map<String, String> params = new HashMap<>();
        params.put("appKey", appKey);
        params.put("timestamp", timestamp);
        params.put("nonce", nonce);

        String calculatedSignature = generateSignature(params, signatureConfig.getAppSecret());

        if (!calculatedSignature.equals(signature)) {
            log.warn("签名验证失败 - 请求签名: {}, 计算签名: {}", signature, calculatedSignature);
            writeErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "无效的签名");
            return false;
        }

        log.debug("签名验证成功");
        return true;
    }

    private String generateSignature(Map<String, String> params, String appSecret) {
        Map<String, String> sortedParams = new TreeMap<>(params);

        StringBuilder stringToSign = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (StringUtils.isNotBlank(entry.getValue())) {
                stringToSign.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
            }
        }
        stringToSign.append("appSecret=").append(appSecret);

        return DigestUtils.md5Hex(stringToSign.toString()).toUpperCase();
    }

    private void writeErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");

        ApiResponse<Void> apiResponse = ApiResponse.error(message);

        try (PrintWriter writer = response.getWriter()) {
            writer.write(convertToJson(apiResponse));
        }
    }

    private String convertToJson(ApiResponse<?> response) {
        return String.format("{\"code\":%d,\"message\":\"%s\",\"data\":null}",
                response.getCode(), response.getMessage());
    }
}
