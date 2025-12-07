package com.wfh.music.music.model.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * @author fenghuanwang
 */
@Data
public class MusicSearchRequest {

    @NotBlank(message = "搜索关键词不能为空")
    private String keyword;
}
