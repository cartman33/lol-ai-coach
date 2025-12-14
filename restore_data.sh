#!/bin/bash

# LoL AI Coach - Elasticsearch 데이터 복구 스크립트
# 백업 파일을 서버의 es-data 볼륨에 복구합니다.

set -e

echo "=========================================="
echo "LoL AI Coach - 데이터 복구 시작"
echo "=========================================="

# 백업 파일명
BACKUP_FILE="lol_data_backup.tar.gz"
PROJECT_NAME="lol-ai-coach"

# 프로젝트 디렉토리 확인
if [ ! -f "docker-compose.yml" ]; then
    echo "❌ 오류: docker-compose.yml 파일을 찾을 수 없습니다."
    echo "   프로젝트 루트 디렉토리에서 실행해주세요."
    exit 1
fi

# 백업 파일 확인
if [ ! -f "$BACKUP_FILE" ]; then
    echo "❌ 오류: 백업 파일 '$BACKUP_FILE'을 찾을 수 없습니다."
    echo "   현재 디렉토리에 백업 파일이 있는지 확인해주세요."
    exit 1
fi

echo "📁 백업 파일: $BACKUP_FILE"
FILE_SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
echo "   크기: $FILE_SIZE"
echo ""

# 안전 확인
echo "⚠️  경고: 이 작업은 기존 Elasticsearch 데이터를 덮어씁니다!"
read -p "계속하시겠습니까? (y/N): " -n 1 -r
echo
if [[ ! $REPLY =~ ^[Yy]$ ]]; then
    echo "복구가 취소되었습니다."
    exit 1
fi

# Docker Compose로 컨테이너 중지 (안전 절차)
echo ""
echo "🛑 1단계: 컨테이너 중지 중..."
docker-compose down

if [ $? -ne 0 ]; then
    echo "⚠️  경고: docker-compose down 실패 (이미 중지된 상태일 수 있습니다)"
fi

# 볼륨 확인 및 생성
VOLUME_NAME="${PROJECT_NAME}_es-data"
echo ""
echo "📦 2단계: 볼륨 확인 중..."
if ! docker volume ls | grep -q "$VOLUME_NAME"; then
    echo "   볼륨이 없습니다. 생성 중..."
    docker volume create "$VOLUME_NAME"
    echo "   ✅ 볼륨 생성 완료"
else
    echo "   ✅ 볼륨 존재 확인: $VOLUME_NAME"
    
    # 기존 데이터 삭제 확인
    echo ""
    echo "⚠️  기존 볼륨에 데이터가 있을 수 있습니다."
    read -p "기존 데이터를 삭제하고 복구하시겠습니까? (y/N): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        echo "   기존 볼륨 삭제 중..."
        docker volume rm "$VOLUME_NAME"
        docker volume create "$VOLUME_NAME"
        echo "   ✅ 볼륨 재생성 완료"
    fi
fi

# 데이터 복구
echo ""
echo "🔄 3단계: 데이터 복구 중... (시간이 걸릴 수 있습니다)"
docker run --rm \
    -v "$VOLUME_NAME:/data" \
    -v "$(pwd):/backup" \
    alpine:latest \
    sh -c "cd /data && tar xzf /backup/$BACKUP_FILE"

if [ $? -eq 0 ]; then
    echo "   ✅ 데이터 복구 완료"
else
    echo "   ❌ 데이터 복구 실패!"
    exit 1
fi

# 볼륨 권한 설정 (Elasticsearch가 접근할 수 있도록)
echo ""
echo "🔧 4단계: 볼륨 권한 설정 중..."
docker run --rm \
    -v "$VOLUME_NAME:/data" \
    alpine:latest \
    chown -R 1000:1000 /data

echo "   ✅ 권한 설정 완료"

# Docker Compose로 컨테이너 재시작
echo ""
echo "🚀 5단계: 컨테이너 재시작 중..."
docker-compose up -d

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ 복구 완료!"
    echo ""
    echo "📊 Elasticsearch 상태 확인:"
    echo "   curl http://localhost:9200"
    echo ""
    echo "⏳ Elasticsearch가 완전히 시작될 때까지 약 30초 정도 기다려주세요."
else
    echo ""
    echo "❌ 컨테이너 재시작 실패!"
    echo "   docker-compose logs를 확인해주세요."
    exit 1
fi

