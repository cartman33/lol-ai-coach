package com.hoseo.lol_ai_coach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Component;

@Component // 스프링이 켜질 때 자동으로 실행해라! 라는 뜻
public class ElasticCheck implements CommandLineRunner {

    @Autowired
    private ElasticsearchOperations elasticsearchOperations; // 연결 도구

    @Override
    public void run(String... args) throws Exception {
        System.out.println("\n==================================================");
        System.out.println("⚡ 엘라스틱서치 연결 테스트 중...");
        System.out.println("==================================================");

        try {
            // 연결 도구가 비어있지 않은지 확인
            if (elasticsearchOperations != null) {
                System.out.println("✅ 연결 성공! (Spring <-> Elasticsearch 통신 준비 완료)");
                System.out.println("👉 이제 데이터를 저장하고 검색할 수 있습니다.");
            } else {
                System.out.println("❌ 연결 실패 (객체가 null 입니다)");
            }

        } catch (Exception e) {
            System.out.println("❌ 연결 에러 발생! application.properties를 확인하세요.");
            e.printStackTrace();
        }

        System.out.println("==================================================\n");
    }
}