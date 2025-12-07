package com.wfh.music.music.model.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @author fenghuanwang
 */
@Data
public class MusicPlayRequest {

    @NotBlank(message = "歌曲详情页链接不能为空")
    private String detailPageUrl;

    private String title;

    private String singer;
}
