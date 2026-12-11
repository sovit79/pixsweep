# PixSweep — Google Play 스토어 등록정보 초안

## 기본 정보
- 앱 이름: **PixSweep: 스와이프 사진 정리**  (EN: PixSweep: Swipe Photo Cleaner)
- 짧은 설명 (80자 이내):
  - KO: 틴더처럼 싹싹!similar·연사·흐린 사진을 스와이프로 정리
  - KO 최종: "스와이프 두 번, 갤러리 절반이 정리됩니다"
  - EN: "Swipe left, free space. Clean similar & blurry photos fast."
- 카테고리: 사진 / Tools
- 연락처: (사용자 이메일 입력)

## 전체 설명 (KO)
갤러리 3만 장, 하나씩 지우고 계신가요?

PixSweep는 사진을 **틴더처럼 좌우 스와이프**로 정리하는 앱입니다.
왼쪽으로 밀면 휴지통, 오른쪽으로 밀면 보관. 1분에 60장씩,
게임하듯 갤러리가 정리됩니다.

🔍 스마트 자동 묶음
- 유사·연사 사진: dHash 해싱으로 똑같은 사진 무리를 자동 찾습니다.
  가장 선명한 한 장에 ★최고 배지가 뜨니 나머지는 밀기만 하면 끝.
- 흐린 사진: 라플라시안 선명도 분석으로 초점 나간 사진을 분류합니다.
- 스크린샷: 캡처만 모아 다시 보는 가치 있는 것만 남깁니다.
- 월별 타임머신: 2년 전 그달 사진부터 정리하세요.

🔒 100% 온디바이스
모든 사진 분석은 스마트폰 안에서만 실행됩니다.
사진도, 메타데이터도 어떤 서버로도 전송되지 않습니다.
계정 가입도 필요 없습니다.

🗑️ 안전한 삭제
삭제 대기열(휴지통)에 모아뒀다가 한 번의 시스템 확인으로
Android 휴지통에 보냅니다. 실수하면 되돌리기 버튼 하나면 복원.

📊 확보 용량 실감
세션마다 "이번에 142MB 확보" 카운터가 뜹니다.
정리 완료 화면에서 누적 수치를 확인하세요.

Premium (월간 구독 / 평생 이용권)
- 유사·연사·흐린 사진 무제한 원클릭 정리
- 대용량 동영상 스와이프 정리 모드
- 광고 제거

## Full description (EN)
30,000 photos and deleting them one by one? Stop.

PixSweep turns gallery cleanup into a 60-second-a-day game. Flick left
for trash, right for keep — that's it. Similar shots and bursts are
auto-grouped with a ★ on the sharpest frame, blurry photos are detected
by on-device sharpness analysis, and screenshots are bundled separately.

100% on-device: no photo or metadata ever leaves your phone. No account.
Deleted photos go to the Android system Trash with one confirmation,
so mistakes are always recoverable — including a per-session Undo stack.

Premium unlocks unlimited smart groups, big-video cleanup and removes ads.

## 데이터 안전 (Play Console Data safety 폼)
| 항목 | 답 |
|---|---|
| 사용자 데이터 수집 | 없음 (사진/메타데이터 전부 기기 내 처리) |
| 광고 SDK (AdMob) 사용 | 예 — 광고 식별자(Advertising ID)가 Google 서버로 전송됨. Data safety에서 "App info & activity → Adverti[sing] data: Advertising ID, 수집·제3자 공유" 체크 |
| Crashlytics/분석 | v1 미사용 |
| 위치 | 미수집 |
| 개인정보 처리방침 URL | (티스토리 게시 후 입력) |

## 심사 체크 (설계상 통과 근거)
- MANAGE_EXTERNAL_STORAGE 미사용 — READ_MEDIA_IMAGES(+API34 부분선택)만
- 삭제는 MediaStore.createTrashRequest 경유(시스템 확인 1회)
- "기기 내부 처리" 문구를 개인정보처리방침·설명에 명시
- targetSdk 35 준수
