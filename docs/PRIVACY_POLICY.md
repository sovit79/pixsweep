# PixSweep 개인정보처리방침 (Privacy Policy)

최종 수정일: 2026-12-11

## 1. 개요
PixSweep(이하 "앱")은 사용자의 사진·동영상을 **기기 내부에서만** 분석하는 갤러리
정리 앱입니다. 본 방침은 앱이 처리하는 데이터의 범위와 취급 방법을 설명합니다.

## 2. 수집하는 개인정보
앱은 다음과 같은 개인정보를 **수집하지 않습니다**:
- 사진, 동영상 파일 본문
- 사진의 EXIF·메타데이터 (촬영 시각, 위치 정보 포함 — 모두 기기 밖으로 전송되지 않음)
- 연락처, 위치, 검색 기록
- 계정 정보 (가입 기능이 없습니다)

## 3. 기기 internally 처리되는 데이터
갤러리 분석을 위해 다음이 **스마트폰 내부 저장소에서만** 생성·저장됩니다:
- 사진별 9×8 축소 썸네일에서 계산한 64비트 해시값(dHash)
- 선명도 점수(Laplacian variance)
- MediaStore 항목 ID, 파일 크기, 폴더명, 삭제 대기/확인 상태
이들은 앱의 로컬 데이터베이스(Room)에만 보관되며 네트워크로 전송되지 않고,
앱 삭제 시 함께 제거됩니다.

## 4. 광고 (AdMob by Google)
무료 버전에는 Google AdMob 광고가 포함됩니다.
- AdMob SDK는 광고personalization을 위해 광고 식별자(Advertising ID) 및
  기기 정보를 Google 서버로 전송할 수 있습니다.
- 이는 사진 내용과는 무관하며, Google의 개인정보처리방침
  (https://policies.google.com/privacy) 을 따릅니다.
- Premium 구매 시 광고 SDK 요청(광고 식별자 전송)이 발생하지 않습니다.
- 사용자는 기기 설정에서 광고 식별자를 재설정하거나 삭제할 수 있습니다.

## 5. 결제 (Google Play)
Premium 구매는 Google Play 결제를 통해 이루어지며, 구매 내역은
Google의 정책을 따릅니다. 앱 자체는 결제 정보를 저장하지 않습니다.

## 6. 삭제된 사진
앱 내 "휴지통"은 Android 시스템 MediaStore Trash API를 사용합니다.
사진은 시스템 휴지통으로 이동하며, Android 기본 정책(보통 30일)에 따라
완전 삭제 전에 사용자가 복원할 수 있습니다.

## 7. 어린이 보호
앱은 광고를 포함하므로 Target Audience에 13세 미만을 포함하지 않습니다.

## 8. 문의
이메일: (입력 필요)

## 9. 변경
방침이 변경될 경우 본 페이지에 게시하고 개정일자를 갱신합니다.

---
(EN summary) PixSweep performs all photo analysis (image hashing, blur detection)
entirely on the device. No photos or photo metadata are transmitted to any server.
The only network data traffic comes from the Google AdMob SDK (advertising ID),
which is disabled for Premium users. Deleting photos uses the Android system
MediaStore Trash API; deleted items remain recoverable by the user until the OS
permanently removes them.
