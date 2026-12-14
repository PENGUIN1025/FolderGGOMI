# 접다 Google Play 출시 준비
기준: 0.4.14 / versionCode 20. 제출 전 실제 SDK 및 Play Console 확인 필요.

## 데이터 보안 예비 답변
- 자체 계정 및 자체 서버 없음. 연락처, 앱 사용 기록, 알림 분류, 해제 사유, 선택 앱, 시간 기록은 기기 내부 처리. 외부 전송 여부 최종 확인.
- AdMob/UMP: IP 기반 대략적 위치, 앱 상호작용, 진단 및 오류 기록, 기기 식별자 수집·공유 여부를 SDK 공식 공개 문서와 실제 설정에 따라 신고. 목적: 광고, 분석, 부정행위 방지 등. 선택/필수 여부 및 일시적 처리 여부 별도 확인.
- Google Play Billing: 구매 내역 및 토큰 처리 범위 확인. 카드 정보 직접 수집하지 않음.
- 전송 중 암호화: 모든 SDK 통신 검증 후 답변.
- 데이터 삭제: 기기 앱 데이터 삭제; Google 구매 기록 및 광고 데이터는 Google 정책에 따름.
- 개인정보처리방침: https://penguin1025.github.io/jeopda-privacy/
- 참고: https://developers.google.com/admob/android/privacy/play-data-disclosure

## 권한 및 심사
- QUERY_ALL_PACKAGES 제거 후 병합 Manifest 확인. 앱 조회, 기본 앱, 브라우저 차단 및 홈 복귀 실기기 테스트.
- 사용 기록, 알림 접근, 오버레이, 연락처, 전화: 권한 안내 및 취소 경로 확인.
- 정확한 알람 거절 시 대체 동작 확인. 기본 홈 변경 및 앱 삭제 방해 금지.
- 광고: UMP 동의 필요 지역/불필요 지역, 설정 변경, 실패/중간 종료/완료 검증.
- 결제: 테스트 계정으로 충전, 중복 방지, 테마 구매 및 복원, 취소/보류/환불 검증.

## 서명 및 등록
- Android Studio Generate Signed Bundle / APK > Android App Bundle > release. 기존 업로드 키가 있다면 재사용. 신규 키는 안전한 외부 위치에 보관하고 비밀번호 및 키를 Git에 넣지 않음.
- Play App Signing 설정 및 업로드 인증서 확인. 기존 배포 versionCode보다 높은 값 필요 여부 확인.
- 스토어 이름, 설명, 아이콘 512x512, 그래픽 1024x500, 실제 스크린샷, 문의 이메일, 개인정보처리방침.
- 광고 포함, 콘텐츠 등급, 대상 연령, 앱 접근 권한, 데이터 보안, 해당 권한 선언 작성.
- 상품 ID 및 가격은 기존 코드와 일치시킴. 테스트 트랙에서 결제 검증.
- 계정별 비공개 테스트 요구사항 확인 후 프로덕션 신청.
- 실제 출시 및 정책 선언은 개발자 검토 후 진행.

## 통합 검증
`./gradlew testDebugUnitTest assembleDebug lintDebug connectedDebugAndroidTest assembleRelease lintRelease bundleRelease`
최신 수정 이후 아직 실행하지 않음. 빌드 성공과 심사 승인 및 실제 기기 동작은 별개.
