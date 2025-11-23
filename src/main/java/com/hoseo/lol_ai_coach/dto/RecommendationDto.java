package com.hoseo.lol_ai_coach.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationDto {
    private Integer championId;
    private String championName;  // 한글 이름
    private String championKey;   // 이미지용 영문 이름
    private double winRate;
    private int totalGames;
    private int wins;
    private int losses;
    private double averageKills;
    private double averageDeaths;
    private double averageAssists;
    private String aiCoachingText; // AI 조언 텍스트
    private String sampleInfo; // 표본 정보 (예: "챌린저/그랜드마스터/마스터 구간 총 N게임 분석")
}

