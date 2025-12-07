package com.wfh.music.music.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wfh.music.music.model.dto.MusicInfo;
import com.wfh.music.music.model.request.MusicPlayRequest;
import com.wfh.music.music.model.request.MusicSearchRequest;
import com.wfh.music.music.model.response.ApiResponse;
import com.wfh.music.music.service.CrawlService;
import com.wfh.music.music.service.PlaywrightService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author fenghuanwang
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class CrawlController {

    private final CrawlService crawlService;
    private final PlaywrightService playwrightService;
    private final ObjectMapper objectMapper;

    @PostMapping("/search")
    public ApiResponse<List<MusicInfo>> searchMusic(@Valid @RequestBody MusicSearchRequest request) {
        try {
            log.debug("搜索请求: {}", request.getKeyword());

            List<MusicInfo> musicList = crawlService.searchSongs(request.getKeyword());

            if (musicList.isEmpty()) {
                return ApiResponse.success("未找到相关歌曲", musicList);
            }

            log.debug("搜索成功: {} 条结果", musicList.size());
            return ApiResponse.success(musicList);

        } catch (Exception e) {
            log.error("搜索失败: {}", e.getMessage(), e);
            return ApiResponse.error("搜索失败: " + e.getMessage());
        }
    }

    @PostMapping("/play-url")
    public ApiResponse<MusicInfo> getPlayUrl(@Valid @RequestBody MusicPlayRequest request) {
        try {
            log.debug("播放链接请求");

            MusicInfo musicInfo = MusicInfo.builder()
                    .title(request.getTitle())
                    .singer(request.getSinger())
                    .detailPageUrl(request.getDetailPageUrl())
                    .build();

            musicInfo = playwrightService.getPlayUrl(musicInfo);

            log.debug("获取播放链接成功");
            return ApiResponse.success(musicInfo);

        } catch (Exception e) {
            log.error("获取播放链接失败: {}", e.getMessage(), e);
            return ApiResponse.error("获取播放链接失败: " + e.getMessage());
        }
    }
}
