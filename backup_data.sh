#!/bin/bash

# LoL AI Coach - Elasticsearch 데이터 백업 스크립트
# 로컬 Docker Volume의 es-data를 압축하여 백업 파일을 생성합니다.

set -e

echo "=========================================="
echo "LoL AI Coach - 데이터 백업 시작"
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

# 기존 백업 파일이 있으면 확인
if [ -f "$BACKUP_FILE" ]; then
    echo "⚠️  기존 백업 파일이 존재합니다: $BACKUP_FILE"
    read -p "덮어쓰시겠습니까? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        echo "백업이 취소되었습니다."
        exit 1
    fi
    rm -f "$BACKUP_FILE"
fi

# Docker 볼륨 확인
VOLUME_NAME="${PROJECT_NAME}_es-data"
if ! docker volume ls | grep -q "$VOLUME_NAME"; then
    echo "❌ 오류: Docker 볼륨 '$VOLUME_NAME'을 찾을 수 없습니다."
    echo "   docker-compose up을 먼저 실행하여 볼륨을 생성해주세요."
    exit 1
fi

echo "📦 볼륨 이름: $VOLUME_NAME"
echo "📁 백업 파일: $BACKUP_FILE"
echo ""

# Elasticsearch 컨테이너가 실행 중이면 중지 (데이터 일관성 보장)
if docker ps | grep -q "es-container"; then
    echo "⚠️  Elasticsearch 컨테이너가 실행 중입니다."
    echo "   데이터 일관성을 위해 컨테이너를 중지합니다..."
    docker-compose stop es
    echo "✅ 컨테이너 중지 완료"
    echo ""
fi

# 볼륨 데이터 백업
echo "🔄 데이터 압축 중... (시간이 걸릴 수 있습니다)"
docker run --rm \
    -v "$VOLUME_NAME:/data:ro" \
    -v "$(pwd):/backup" \
    alpine:latest \
    tar czf /backup/"$BACKUP_FILE" -C /data .

if [ $? -eq 0 ]; then
    # 파일 크기 확인
    FILE_SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
    echo ""
    echo "✅ 백업 완료!"
    echo "   파일: $BACKUP_FILE"
    echo "   크기: $FILE_SIZE"
    echo ""
    echo "📤 다음 단계:"
    echo "   1. scp $BACKUP_FILE user@서버IP:/path/to/project/"
    echo "   2. 서버에서 restore_data.sh 실행"
else
    echo ""
    echo "❌ 백업 실패!"
    exit 1
fi

