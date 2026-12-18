# 운명의 룰렛

친구들과 폰 한 대로 즐기는 안드로이드 파티 룰렛입니다.

## 다운로드

**[최신 APK 내려받기](https://github.com/usqdiy/Roulette-of-Fate/releases/latest/download/fate-roulette.apk)** (안드로이드 7.0 이상)

파일을 열고 "이 출처 허용"을 켠 뒤 설치하세요. 새 버전은 기존 앱 위에 그대로 설치하면 됩니다.

## 기능

- 2~20명 참가, 2~100칸 룰렛, 칸마다 점수, 코인, 상세 설명
- 특수 칸: 전원 당첨, 2명 당첨, 점수 뺏기, 꽝, 한 번 더
- 결과를 거부하면 미리 정한 벌칙이 하나 나옴
- 아이템: PASS, 상대 지목, 더블
- 룰렛 세트 저장과 불러오기
- 잠시 쉬기, 목표 점수나 라운드 수로 게임 종료, 시상식
- 앱이 꺼져도 진행 중이던 라운드부터 이어하기
- 밝은 화면과 어두운 화면 지원
- 인터넷 없이 동작

점수와 코인은 게임용 숫자이며 실제 돈과 관계가 없습니다.

## 개발

Kotlin, Jetpack Compose, Room으로 만들었습니다.

```
./gradlew testDebugUnitTest assembleRelease
```

`main`에 코드를 올리면 GitHub Actions가 테스트한 뒤 새 릴리즈에 APK를 올립니다. 릴리즈 설명은 `CHANGES.md`에서 가져옵니다.

`signing/sideload.jks`는 개인 설치용 서명 키입니다. 스토어에 올리거나 널리 배포하려면 새 키를 만들어
GitHub Secrets로 옮기고 `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` 환경 변수로 전달하세요.

Pretendard 글꼴은 SIL Open Font License 1.1을 따릅니다.
