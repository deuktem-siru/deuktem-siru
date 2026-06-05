# 배포 가이드 — 득템시루

[문서 목차](../README.md)

EC2(Ubuntu 22.04, `t3.small`+, 탄력적 IP, `/opt/deuktemsiru/app.jar`)와 비공개 RDS PostgreSQL 18.7(`deuktemsiru` DB, `application-prod.properties`의 Flyway + `ddl-auto=validate`) 수동 배포 절차다(로컬 실행: [Backend README](../../backend/README.md#시작하기), S3 전환: [기술 구조](../architecture/overview.md)).

## AWS 리소스

- 보안 그룹: `sg-app`(EC2)은 22(내 IP)·8080(ALB 보안 그룹만), `sg-db`(RDS)는 5432(`sg-app`만)를 허용하고 Route53 + ACM + ALB(HTTPS 443 → 8080)를 연결한다.

### 배포 전 DB 준비

Flyway V1~V5는 변경분이므로 빈 DB에서 바로 `prod`를 기동할 수 없다(`create-drop` 운영 사용 금지). 첫 배포 전 JPA 엔티티와 V1~V5에 맞는 초기 스키마를 구성하고 테스트 DB에서 Flyway 적용·`ddl-auto=validate` 기동을 먼저 검증한다.

## EC2 초기 셋업

```bash
sudo apt update && sudo apt install -y openjdk-21-jre-headless
sudo useradd -r -m -s /bin/bash app
sudo mkdir -p /opt/deuktemsiru && sudo chown app:app /opt/deuktemsiru

sudo tee /etc/deuktemsiru.env >/dev/null <<'ENV'
SPRING_PROFILES_ACTIVE=prod
SPRING_DATASOURCE_URL=jdbc:postgresql://<RDS_ENDPOINT>:5432/deuktemsiru
SPRING_DATASOURCE_USERNAME=<USER>
SPRING_DATASOURCE_PASSWORD=<PASSWORD>
APP_JWT_SECRET=<64자 이상 랜덤 문자열>
ENV
sudo chmod 600 /etc/deuktemsiru.env && sudo chown app:app /etc/deuktemsiru.env

sudo tee /etc/systemd/system/deuktemsiru.service >/dev/null <<'UNIT'
[Unit]
Description=Deuktemsiru Backend
After=network.target
[Service]
User=app
WorkingDirectory=/opt/deuktemsiru
EnvironmentFile=/etc/deuktemsiru.env
ExecStart=/usr/bin/java -jar /opt/deuktemsiru/app.jar
SuccessExitStatus=143
Restart=on-failure
RestartSec=5
[Install]
WantedBy=multi-user.target
UNIT
sudo systemctl daemon-reload && sudo systemctl enable deuktemsiru
```

필요 시 `/etc/deuktemsiru.env`에 `APP_FCM_ENABLED=true`, `GOOGLE_APPLICATION_CREDENTIALS=<JSON 경로>`, `APP_ADMIN_TOKEN=<32자 이상 랜덤 문자열>`(미설정 시 `/api/v1/admin/**` 401), `OTEL_EXPORTER_OTLP_ENDPOINT=http://<OTEL_COLLECTOR>:4318`(미설정 시 OTLP 내보내기 비활성)을 추가한다.

## 수동 배포

DB 변경 전 RDS 스냅샷을 확인한다(로컬 이미지 `/opt/deuktemsiru/uploads/menu-images`는 인스턴스 교체 시 별도 백업 필요). 공유 코어가 순수 Kotlin/JVM 모듈이므로 JDK 21이 설치된 어느 OS에서나 `backend/`에서 빌드한 JAR를 그대로 EC2(Linux JDK 21)에 배포할 수 있다(Testcontainers 통합 테스트 실행 시 Docker 필요).

```bash
./gradlew clean check bootJar
scp -i <SSH_KEY_PATH> <BOOT_JAR_PATH> ubuntu@<EC2_HOST>:/home/ubuntu/app.jar
ssh -i <SSH_KEY_PATH> ubuntu@<EC2_HOST>
```

```bash
bash <<'DEPLOY'
set -e
sudo systemctl stop deuktemsiru
sudo install -o app -g app -m 0644 /home/ubuntu/app.jar /opt/deuktemsiru/app.jar
sudo systemctl restart deuktemsiru
for i in $(seq 1 12); do
  if curl -fsS http://127.0.0.1:8080/actuator/health; then exit 0; fi
  sleep 5
done
sudo journalctl -u deuktemsiru -n 100 --no-pager
exit 1
DEPLOY
```

## 운영 확인 및 장애 점검

```bash
sudo systemctl status deuktemsiru
sudo journalctl -u deuktemsiru -f
sudo systemctl restart deuktemsiru
curl -fsS http://127.0.0.1:8080/actuator/health
```

운영 전 `prod`·JWT 시크릿·디버그 로그인 차단·가상 스레드 활성화, RDS 백업(7일+), CloudWatch 알람(CPU 80%, RDS 연결, 5xx)을 확인한다.

| 증상 | 점검 |
| --- | --- |
| 서비스 `failed` / 배포 미반영 | `journalctl -u deuktemsiru -n 200`(환경변수·JDK), `/opt/deuktemsiru/app.jar` 타임스탬프 |
| DB `Connection refused` / OOM | `sg-db`의 `sg-app` 허용·엔드포인트, 인스턴스 상향 또는 `JAVA_TOOL_OPTIONS=-Xmx512m` |

## 앱 릴리스 설정

[Android 환경 설정](../../android-app/README.md#환경-설정)에 따라 HTTPS `BACKEND_BASE_URL`(끝 `/`), 앱별 Kakao 키·패키지명·릴리스 키 해시, Firebase·서버 FCM, 기존 서명 키(커밋 금지)를 준비하고 `android-app` 루트에서 빌드한다:

```bash
./gradlew :buyer:assembleRelease :seller:assembleRelease
```

`<모듈>/build/outputs/apk/release/`의 APK 서명을 확인하고 실기기에서 [구매자](../../android-app/buyer/README.md#사용-방법)·[판매자](../../android-app/seller/README.md#사용-방법)의 로그인 → 주문 → 승인 → 픽업 → 푸시를 검증한다.
