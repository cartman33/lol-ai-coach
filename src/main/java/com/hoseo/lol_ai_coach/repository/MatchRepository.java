package com.hoseo.lol_ai_coach.repository;

import com.hoseo.lol_ai_coach.entity.MatchData;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchRepository extends ElasticsearchRepository<MatchData, String> {
    // ElasticsearchRepository의 기본 메서드 사용
    // 필요시 커스텀 쿼리 메서드 추가 가능
}

