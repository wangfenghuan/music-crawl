package com.wfh.music.music.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author fenghuanwang
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MusicInfo {

    private String songId;

    private String title;

    private String singer;

    private String playUrl;

    private String detailPageUrl;

    private String lyrics;
}
