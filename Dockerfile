# 1. 안정적인 Amazon Corretto 17 버전 사용 (기존 openjdk 대체)
FROM amazoncorretto:17

# 2. 작업 폴더 설정
WORKDIR /app

# 3. 빌드된 jar 파일을 도커 안으로 복사
COPY build/libs/*.jar app.jar

# 4. 실행 명령어
ENTRYPOINT ["java", "-jar", "app.jar"]