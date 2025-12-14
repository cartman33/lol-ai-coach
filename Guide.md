# LoL AI Coach - GCP 배포 가이드

본 문서는 LoL AI Coach 프로젝트를 Google Cloud Platform (GCP)에 배포하는 방법을 안내합니다.

---

## 목차

1. [GCP 인스턴스 생성](#1-gcp-인스턴스-생성)
2. [필수 소프트웨어 설치](#2-필수-소프트웨어-설치)
3. [프로젝트 설정](#3-프로젝트-설정)
4. [시스템 설정](#4-시스템-설정)
5. [데이터 복구](#5-데이터-복구)
6. [실행 및 접속](#6-실행-및-접속)
7. [문제 해결](#7-문제-해결)

---

## 1. GCP 인스턴스 생성

### 1.1 VM 인스턴스 생성

1. **GCP 콘솔 접속**: https://console.cloud.google.com/
2. **Compute Engine > VM 인스턴스** 메뉴로 이동
3. **인스턴스 만들기** 클릭

### 1.2 인스턴스 사양 설정

**⚠️ 중요: Elasticsearch 구동을 위해 최소 사양이 필요합니다.**

| 항목 | 권장 설정 | 최소 요구사항 |
|------|----------|--------------|
| **머신 유형** | e2-medium (2 vCPU, 4GB RAM) | e2-medium 이상 필수 |
| **OS** | Ubuntu 20.04 LTS 이상 | Ubuntu 20.04 LTS 이상 |
| **부팅 디스크** | 20GB 이상 | 20GB 이상 |
| **방화벽** | HTTP 트래픽 허용 체크 | HTTP, HTTPS 체크 |

**⚠️ 주의**: PDF 강의 자료의 e2-micro (1GB RAM)는 **Elasticsearch 실행이 불가능**합니다. 반드시 **e2-medium (4GB RAM) 이상**을 사용하세요.

### 1.3 방화벽 규칙 설정

**방화벽 탭**에서 다음 포트를 허용하도록 설정:

- **HTTP (80)**: 웹 서비스 접근용
- **HTTPS (443)**: SSL/TLS 접근용 (선택사항)
- **8080**: Spring Boot 기본 포트 (개발/테스트용, 선택사항)

또는 인스턴스 생성 후 **VPC 네트워크 > 방화벽**에서 규칙을 추가할 수 있습니다.

### 1.4 외부 IP 주소 확인

인스턴스 생성 후 **외부 IP 주소**를 확인하고 기록해둡니다. (예: `34.123.45.67`)

---

## 2. 필수 소프트웨어 설치

### 2.1 SSH 접속

GCP 콘솔에서 **SSH** 버튼을 클릭하거나, 로컬 터미널에서:

```bash
ssh -i ~/.ssh/gcp_key username@외부IP주소
```

### 2.2 시스템 업데이트

```bash
sudo apt update
sudo apt upgrade -y
```

### 2.3 Git 설치

```bash
sudo apt install git -y
```

설치 확인:
```bash
git --version
```

### 2.4 Docker 설치

```bash
curl -s https://get.docker.com/ | sudo sh
```

설치 확인:
```bash
docker --version
```

### 2.5 Docker 권한 설정

현재 사용자를 docker 그룹에 추가:

```bash
sudo usermod -aG docker $USER
```

**⚠️ 중요**: 권한 변경을 적용하려면 **SSH 세션을 종료하고 다시 접속**해야 합니다.

재접속 후 확인:
```bash
docker ps
# 오류 없이 실행되면 성공
```

### 2.6 Docker Compose 설치

```bash
sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose
```

설치 확인:
```bash
docker-compose --version
```

---

## 3. 프로젝트 설정

### 3.1 프로젝트 클론

```bash
# 프로젝트 디렉토리로 이동 (예: 홈 디렉토리)
cd ~

# Git 저장소 클론 (실제 저장소 URL로 변경)
git clone https://github.com/your-username/lol-ai-coach.git

# 프로젝트 디렉토리로 이동
cd lol-ai-coach
```

### 3.2 환경 변수 설정

`.env` 파일을 생성하고 API 키를 입력합니다:

```bash
# 템플릿 파일 복사
cp .env.template .env

# 파일 편집
nano .env
```

`.env` 파일 내용 예시:

```env
RIOT_API_KEY=RGAPI-your-riot-api-key-here
GOOGLE_API_KEY=AIzaSy-your-google-api-key-here
```

**⚠️ 중요**: 
- 실제 API 키 값을 입력해야 합니다.
- 이 파일은 Git에 업로드되지 않습니다 (`.gitignore`에 포함됨).

저장 후 종료: `Ctrl + X`, `Y`, `Enter`

---

## 4. 시스템 설정

### 4.1 Elasticsearch 메모리 설정 (필수)

Elasticsearch가 정상적으로 실행되려면 다음 시스템 설정이 **필수**입니다:

```bash
sudo sysctl -w vm.max_map_count=262144
```

**영구 적용** (서버 재시작 후에도 유지):

```bash
echo "vm.max_map_count=262144" | sudo tee -a /etc/sysctl.conf
```

확인:
```bash
sysctl vm.max_map_count
# 출력: vm.max_map_count = 262144
```

**⚠️ 이 설정 없이는 Elasticsearch 컨테이너가 시작되지 않습니다!**

---

## 5. 데이터 복구

로컬에서 수집한 데이터를 서버로 이관하는 방법입니다.

### 5.1 로컬에서 백업 생성

**로컬 컴퓨터**에서 프로젝트 루트 디렉토리로 이동:

```bash
cd /path/to/lol-ai-coach
```

백업 스크립트 실행 권한 부여:

```bash
chmod +x backup_data.sh
```

백업 실행:

```bash
./backup_data.sh
```

백업 파일 `lol_data_backup.tar.gz`가 생성됩니다.

### 5.2 서버로 파일 전송

**로컬 컴퓨터**에서 `scp` 명령어로 파일 전송:

```bash
scp lol_data_backup.tar.gz username@서버외부IP:/home/username/lol-ai-coach/
```

예시:
```bash
scp lol_data_backup.tar.gz user@34.123.45.67:~/lol-ai-coach/
```

### 5.3 서버에서 데이터 복구

**서버**에 SSH 접속 후:

```bash
cd ~/lol-ai-coach
```

복구 스크립트 실행 권한 부여:

```bash
chmod +x restore_data.sh
```

복구 실행:

```bash
./restore_data.sh
```

스크립트가 다음 작업을 자동으로 수행합니다:
1. 컨테이너 중지 (`docker-compose down`)
2. 볼륨 확인 및 생성
3. 백업 파일 압축 해제
4. 권한 설정
5. 컨테이너 재시작 (`docker-compose up -d`)

**⏳ 주의**: Elasticsearch가 완전히 시작될 때까지 약 30초~1분 정도 소요됩니다.

---

## 6. 실행 및 접속

### 6.1 Docker Compose로 서비스 시작

프로젝트 루트 디렉토리에서:

```bash
docker-compose up -d
```

**백그라운드 실행** 확인:

```bash
docker-compose ps
```

예상 출력:
```
NAME                STATUS
es-container        Up
kibana-container    Up
```

### 6.2 Spring Boot 애플리케이션 빌드 및 실행

**방법 1: Gradle Wrapper 사용 (권장)**

```bash
# 빌드
./gradlew build

# 실행 (백그라운드)
nohup ./gradlew bootRun > app.log 2>&1 &
```

**방법 2: JAR 파일 실행**

```bash
# 빌드
./gradlew build

# JAR 파일 실행 (백그라운드)
nohup java -jar build/libs/lol-ai-coach-0.0.1-SNAPSHOT.jar > app.log 2>&1 &
```

**방법 3: systemd 서비스로 등록 (프로덕션 권장)**

서비스 파일 생성:

```bash
sudo nano /etc/systemd/system/lol-ai-coach.service
```

내용:

```ini
[Unit]
Description=LoL AI Coach Application
After=network.target

[Service]
Type=simple
User=your-username
WorkingDirectory=/home/your-username/lol-ai-coach
ExecStart=/usr/bin/java -jar /home/your-username/lol-ai-coach/build/libs/lol-ai-coach-0.0.1-SNAPSHOT.jar
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

서비스 시작:

```bash
sudo systemctl daemon-reload
sudo systemctl enable lol-ai-coach
sudo systemctl start lol-ai-coach
```

상태 확인:

```bash
sudo systemctl status lol-ai-coach
```

### 6.3 포트 포워딩 설정 (선택사항)

Spring Boot는 기본적으로 8080 포트에서 실행됩니다. 80 포트로 접근하려면:

**방법 1: docker-compose.yml 수정**

`docker-compose.yml`에 Spring Boot 서비스를 추가하거나, 기존 설정을 수정:

```yaml
services:
  app:
    build: .
    ports:
      - "80:8080"
    env_file:
      - .env
    depends_on:
      - es
```

**방법 2: iptables 포트 포워딩**

```bash
sudo iptables -t nat -A PREROUTING -p tcp --dport 80 -j REDIRECT --to-port 8080
```

### 6.4 접속 확인

브라우저에서 다음 URL로 접속:

```
http://외부IP주소
```

또는 포트 번호를 포함:

```
http://외부IP주소:8080
```

**✅ 성공**: LoL AI Coach 메인 페이지가 표시되면 배포 완료!

---

## 7. 문제 해결

### 7.1 Elasticsearch 시작 실패

**증상**: `docker-compose ps`에서 es-container가 계속 재시작됨

**해결**:
```bash
# 시스템 설정 확인
sysctl vm.max_map_count
# 262144이 아니면 다시 설정

# 로그 확인
docker-compose logs es

# 볼륨 권한 확인
docker volume inspect lol-ai-coach_es-data
```

### 7.2 메모리 부족 오류

**증상**: Elasticsearch가 OOM (Out of Memory)으로 종료됨

**해결**:
- 인스턴스 사양을 e2-medium 이상으로 업그레이드
- `docker-compose.yml`에서 `ES_JAVA_OPTS` 메모리 설정 조정

### 7.3 포트 접근 불가

**증상**: 브라우저에서 접속이 안 됨

**해결**:
```bash
# 방화벽 규칙 확인
sudo ufw status
# 또는 GCP 콘솔에서 방화벽 규칙 확인

# 애플리케이션 실행 확인
curl http://localhost:8080
# 로컬에서는 접속되지만 외부에서 안 되면 방화벽 문제
```

### 7.4 환경 변수 로드 실패

**증상**: API 키 관련 오류

**해결**:
```bash
# .env 파일 확인
cat .env

# 환경 변수 확인 (애플리케이션 실행 시)
echo $RIOT_API_KEY
echo $GOOGLE_API_KEY
```

### 7.5 데이터 복구 실패

**증상**: `restore_data.sh` 실행 시 오류

**해결**:
```bash
# 백업 파일 확인
ls -lh lol_data_backup.tar.gz

# 볼륨 확인
docker volume ls

# 수동 복구 시도
docker run --rm -v lol-ai-coach_es-data:/data -v $(pwd):/backup alpine:latest tar xzf /backup/lol_data_backup.tar.gz -C /data
```

---

## 8. 유지보수

### 8.1 로그 확인

```bash
# Docker Compose 로그
docker-compose logs -f

# Spring Boot 로그 (JAR 실행 시)
tail -f app.log

# systemd 서비스 로그
sudo journalctl -u lol-ai-coach -f
```

### 8.2 데이터 백업 (정기적)

```bash
# 서버에서 백업 생성
./backup_data.sh

# 로컬로 다운로드
scp username@서버IP:~/lol-ai-coach/lol_data_backup.tar.gz ./
```

### 8.3 서비스 재시작

```bash
# Docker Compose 재시작
docker-compose restart

# Spring Boot 재시작 (systemd)
sudo systemctl restart lol-ai-coach
```

---

## 9. 추가 참고사항

### 9.1 비용 최적화

- **인스턴스 중지**: 사용하지 않을 때 인스턴스를 중지하여 비용 절감
- **스냅샷 생성**: 중요한 데이터는 정기적으로 스냅샷 생성

### 9.2 보안 강화

- **SSH 키 인증**: 비밀번호 인증 대신 SSH 키 사용
- **방화벽 규칙**: 필요한 포트만 개방
- **API 키 보안**: `.env` 파일은 절대 Git에 커밋하지 않기

### 9.3 모니터링

- **GCP 모니터링**: Cloud Monitoring으로 리소스 사용량 확인
- **Elasticsearch 헬스 체크**: `curl http://localhost:9200/_cluster/health`

---

## 10. 체크리스트

배포 전 확인사항:

- [ ] GCP 인스턴스 생성 (e2-medium 이상)
- [ ] 방화벽 규칙 설정 (80, 443, 8080)
- [ ] Git, Docker, Docker Compose 설치 완료
- [ ] Docker 권한 설정 및 재접속 완료
- [ ] 프로젝트 클론 완료
- [ ] `.env` 파일 생성 및 API 키 입력 완료
- [ ] `vm.max_map_count=262144` 설정 완료
- [ ] 데이터 백업 및 복구 완료 (선택사항)
- [ ] `docker-compose up -d` 실행 완료
- [ ] Spring Boot 애플리케이션 실행 완료
- [ ] 브라우저에서 접속 확인 완료

---

**배포 완료!** 🎉

문제가 발생하면 위의 [문제 해결](#7-문제-해결) 섹션을 참고하거나, 프로젝트 이슈 트래커에 문의하세요.

