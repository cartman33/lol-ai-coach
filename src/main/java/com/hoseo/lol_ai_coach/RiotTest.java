package com.hoseo.lol_ai_coach;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class RiotTest {
    public static void main(String[] args) {
        // API 키는 코드에 적지 않고 환경 변수 RIOT_API_KEY에서 읽습니다.
        String myApiKey = System.getenv("RIOT_API_KEY");
        if (myApiKey == null || myApiKey.isBlank()) {
            System.out.println("환경 변수 RIOT_API_KEY가 설정되지 않았습니다.");
            return;
        }

        try {
            System.out.println(">>> 챌린저 리그 정보를 요청합니다...");

            // 1. 주소 변경: 챌린저 리그(솔로 랭크) 목록 요청 주소
            String urlStr = "https://kr.api.riotgames.com/lol/league/v4/challengerleagues/by-queue/RANKED_SOLO_5x5?api_key=" + myApiKey;
            URL url = new URL(urlStr);

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            int responseCode = connection.getResponseCode();

            if (responseCode == 200) {
                // 데이터 읽기
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                StringBuffer response = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();

                System.out.println("=== 챌린저 명단 수신 성공! ===");

                // 데이터가 엄청 기니까 앞부분 500글자만 잘라서 보여줍니다.
                String result = response.toString();
                System.out.println(result.substring(0, 500) + "...");

                System.out.println("\n>>> 이 데이터 안에 'summonerId'들이 들어있습니다. 이걸로 전적을 캘 겁니다!");

            } else {
                System.out.println("실패! 응답 코드: " + responseCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}