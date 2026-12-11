# PixSweep — 스와이프 사진 정리기

> 틴더처럼 넘기면 갤러리가 비워집니다. 100% 온디바이스.

Galaxy Fold7(Android 17)에서 빌드·검증한 Kotlin/Compose 앱입니다.

## 기능
- **dHash 64-bit 클러스터링** — 연사·유사 사진을 1시간 윈도우 O(N·k)로 묶고, 선명도 최고장에 ★최고 배지
- **라플라시안 분산 blur 점수** — 128px 썸네일에서 흐린 사진 자동 분류 (cutoff 110)
- **틴더형 스와이프 덱** — Animatable 드래그·회전·KEEP/DELETE 오버레이, 세션 undo 스택
- **MediaStore.createTrashRequest** 일괄 휴지통 — 시스템 확인 1회, OS 복원 정책 준수
- **Room 캐시** — mediaId+dateModified 기준 1회 분석, 2만 장 재스캔 무시
- 수익화: 하단 배너(대시보드·휴지통) / 리워드 +10회 / 인터스티셜 / Premium 제거·무제한
- 개인정보: 사진·메타데이터 전부 기기 내 처리 → [정책](docs/privacy.html)

## 빌드
```bash
gradle :app:assembleDebug     # JDK21, AGP 8.7.3, Kotlin 2.0.21, compileSdk 35
gradle :app:testDebugUnitTest # 알고리즘 순수함수 7 tests
gradle :app:bundleRelease     # AAB (release keystore 서명)
```
- 릴리즈 서명: `keystore.properties`(gitignore) 가리키는 키스토어 필요 — 저장소에 없음
- AdMob unit ID는 현재 공식 test 상수(BuildConfig) — 콘솔 등록 후 4개 교체

## 구조
```
analyze/   ImageAnalysis(dHash·blur·순수함수) Clusterer ThumbDecode AnalysisWorker(WorkManager)
data/      Room(PhotoEntity/Dao) MediaScanner
ui/        AppRoot(Scaffold insets) Dashboard/Swipe/Trash/Done/Onboarding + QuotaDialog·AdBanner
AppViewModel  stats·queue·undo·daily quota
BillingManager / ads/AdsManager  수익화 배선(test unit)
```

## 검증 기록 (2026-12-11, SM-F966N)
| 항목 | 판정 근거 | 관측 |
|---|---|---|
| 단위 테스트 | gradle test 리포트 | 7/7 통과 |
| 스캔→분석→대시보드 | 실기기 스크린샷 | 686장 인덱스, 유사 28묶음/흐린 4장 집계 |
| 스와이프·undo·배지 | 실기기 스크린샷 | 1/30 → +4MB → undo 후 +0MB, 휴지통 badge 1 |
| 쿼타 게이트 | shared_prefs left=0 후 덱 진입 | "영상 보고 +10회" 다이얼로그 표시 |
| AAB 서명 | keytool PIXSWEEP.RSA | SHA256 14:8E:98:35…6C:9E (CN=sovit) |
| 광고 fill | logcat | 이 기기만 AdShield로 pagead2 차단 (환경 이슈) |

## ☕ 후원 (Solana)
- SOL·USDC·USDT 한 주소: `7ezFFRe8fvEPPFySXcgUZoh9sHWN7De7gDCEVceVgDGm` (SPL 만 지원, 다른 네트워크로 보내면 복구 불가. 다른 주소를 요구하면 사칭 사기)
- 앱 구매(Premium)가 가장 큰 후원입니다. 그 다음 코인.
