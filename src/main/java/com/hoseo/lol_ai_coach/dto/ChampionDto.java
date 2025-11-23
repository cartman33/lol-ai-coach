package com.hoseo.lol_ai_coach.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChampionDto {
    private Integer id;
    private String key;  // 영어 이름 (이미지 URL용)
    private String name; // 한글 이름 (화면 표시용)
}

