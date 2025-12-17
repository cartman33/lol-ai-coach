package com.hoseo.lol_ai_coach.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "matches")
public class MatchData {
    
    @Id
    private String matchId;
    
    @Field(type = FieldType.Long)
    private Long gameCreation;
    
    @Field(type = FieldType.Long)
    private Long gameDuration;
    
    @Field(type = FieldType.Integer)
    private Integer queueId;
    
    @Field(type = FieldType.Nested)
    private List<Participant> participants;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Participant {
        @Field(type = FieldType.Integer)
        private Integer championId;
        
        @Field(type = FieldType.Integer)
        private Integer teamId; // 100 또는 200
        
        @Field(type = FieldType.Boolean)
        private Boolean win;
        
        @Field(type = FieldType.Integer)
        private Integer kills;
        
        @Field(type = FieldType.Integer)
        private Integer deaths;
        
        @Field(type = FieldType.Integer)
        private Integer assists;
        
        @Field(type = FieldType.Keyword)
        private String teamPosition; // TOP, JUNGLE, MIDDLE, BOTTOM, UTILITY
        
        @Field(type = FieldType.Keyword)
        private String lane; // TOP, JUNGLE, MIDDLE, BOTTOM, NONE
        
        @Field(type = FieldType.Keyword)
        private String role; // DUO_CARRY, DUO_SUPPORT, SOLO 등
        
        @Field(type = FieldType.Integer)
        private Integer totalDamageDealt;
        
        @Field(type = FieldType.Integer)
        private Integer totalDamageTaken;
        
        @Field(type = FieldType.Integer)
        private Integer goldEarned;
        
        @Field(type = FieldType.Integer)
        private Integer level;

        // 참가자가 구매한 아이템 슬롯 (Riot API: item0 ~ item5)
        @Field(type = FieldType.Integer)
        private Integer item0;

        @Field(type = FieldType.Integer)
        private Integer item1;

        @Field(type = FieldType.Integer)
        private Integer item2;

        @Field(type = FieldType.Integer)
        private Integer item3;

        @Field(type = FieldType.Integer)
        private Integer item4;

        @Field(type = FieldType.Integer)
        private Integer item5;
    }
}

