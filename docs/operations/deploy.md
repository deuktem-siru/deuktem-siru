# 배포 가이드 — 득템시루

[문서 목차](../README.md)

EC2(Ubuntu 22.04, `t3.small`+, 탄력적 IP, `/opt/deuktemsiru/app.jar`)와 비공개 RDS PostgreSQL 18.7(`deuktemsiru` DB, `application-prod.properties`의 Flyway + `ddl-auto=validate`) 수동 배포 절차다(로컬 실행: [Backend README](../../backend/README.md#시작하기), S3 전환: [기술 구조](../architecture/overview.md)).

## GitHub Actions 배포

[Deploy backend](../../.github/workflows/deploy.yml)는 main에서 수동 실행한다. 먼저 EC2 서비스와 환경 파일을 아래 절차로 준비하고 RDS 스냅샷 및 이전 JAR과 신규 DB의 호환성을 확인한다. GitHub의 production 환경에 승인자와 main 브랜치 제한을 설정하고 `EC2_HOST`(호스트명), `EC2_SSH_KEY`(ubuntu 전용 키), `EC2_KNOWN_HOSTS`(별도로 확인한 서버 공개키 행)를 환경 시크릿으로 등록한다. 실행기에서 SSH 연결이 가능해야 한다.

테스트·빌드 후 승인된 JAR을 설치한다. 헬스체크 실패 시 직전 JAR을 복원하며 DB는 되돌리지 않는다. 최초 배포 실패 시 서비스를 중지한다. 배포가 성공해도 두 앱에서 [검증 기준](../development/verification.md)에 따라 실기기 동작을 확인한다.

## AWS 리소스

- 보안 그룹: `sg-app`(EC2)은 22(내 IP)·8080(ALB 보안 그룹만), `sg-db`(RDS)는 5432(`sg-app`만)를 허용하고 Route53 + ACM + ALB(HTTPS 443 → 8080)를 연결한다.

### 배포 전 DB 준비

빈 DB는 Flyway B5로 생성하고 기존 DB는 V1~V5 이력을 유지한다. 두 경우 모두 이후 버전 SQL을 적용하고 Hibernate validate로 검사한다. 운영에서 create-drop을 사용하지 않는다.

이미지는 기본적으로 로컬에 저장한다. 운영 전 기존 파일을 `aws s3 sync /opt/deuktemsiru/uploads/menu-images/ s3://버킷/menu-images/`로 복사하고 인스턴스 역할에 해당 경로의 GetObject·PutObject만 허용한다. `APP_UPLOAD_S3_ENABLED=true`, `APP_UPLOAD_S3_BUCKET`, `AWS_REGION`을 설정한 뒤 재기동하고 기존 및 신규 이미지 URL을 확인한다. 로컬로 복귀할 때는 신규 파일도 먼저 동기화한다.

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

필요 시 `/etc/deuktemsiru.env`에 `APP_FCM_ENABLED=true`, `GOOGLE_APPLICATION_CREDENTIALS=<JSON 경로>`, `APP_ADMIN_TOKEN=<32자 이상 랜덤 문자열>`(미설정 시 `/api/v1/admin/**` 401), `OTEL_EXPORTER_OTLP_ENDPOINT=http://<OPENOBSERVE_HOST>:5080/api/default`, `OTEL_EXPORTER_OTLP_HEADERS=Authorization=Basic%20<BASE64_CREDENTIAL>`, `OTEL_METRICS_EXPORT_ENABLED=true`(미설정 시 OTLP 내보내기 비활성, 로그는 `OTEL_LOGS_EXPORT_ENABLED=true`로 선택 활성화)를 추가한다.

OpenObserve UI(`http://127.0.0.1:5080`)에서 트레이스·로그와 `MetricsConfig` 비즈니스 게이지(`deuktemsiru.orders.total`, `deuktemsiru.stores.total`, `deuktemsiru.members.total`), 주문·출금 신청별 HTTP 5xx 비율과 지연 시간을 확인한다.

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

`prod`에서 `app.security.dev-endpoints-enabled=true`로 설정하면 서버가 기동을 거부한다. 운영 전 `prod`·JWT 시크릿·디버그 로그인 차단·가상 스레드 활성화, RDS 백업(7일+), CloudWatch 알람(CPU 80%, RDS 연결, 5xx)을 확인한다.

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
