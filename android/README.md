# 토빗의 뜻밖의 여정 (Android)

[`win32/`](../win32) 의 WinAPI C++ 게임을 자바 안드로이드 앱으로 옮긴 것. 안드로이드 5.0 이상, 외부 라이브러리와 권한 없음.

## 빌드
- Android Studio 에서 이 폴더를 연다. (이 Gradle 설정은 아직 실제로 돌려 보지 않았다. APK 는 아래 build.sh 로 만들었다.)
- 또는 Ubuntu 에서 `./build.sh` → `build/Tobbit.apk`

서명 키는 저장소에 넣지 않는다. `build.sh` 는 `tobbit-test.keystore`(비밀번호 android)가 없으면 새로 만든다. 키가 바뀌면 이미 설치한 앱 위에 덮어 설치할 수 없다.

## 구조 (app/src/main/java/com/develup4/tobbit)
| 파일 | 원본 |
|---|---|
| Game | CGame, CTitle, CStageSelect, CPlay, CGameUI, CEnding |
| GameMap | CGameMap, CItem |
| Actor / Hero / Monster | CCharacter 와 CAction 들 / CHero, CInputListener / CMonster, CCowardly |
| Platform, AndroidPlatform, GameView, MainActivity | 그리기, 소리, 입력 (WinAPI 부분) |

## 도구
- `tools/convert_assets.py ../win32/target app/src/main` : BMP→투명 PNG, WAV→OGG 변환
- `tools/desktop-test` : 같은 게임 로직을 PC 에서 자동 플레이로 검증

## 원본과 다른 점
- 터치 버튼, 일시정지, 화면 비율에 맞춘 넓은 시야. 단어는 토빗 앞에 그린다.
- 게임 속도는 원본 상수(FRAMERATE 30) 기준의 고정 30틱. `Const.FRAMERATE` 는 연출 시간과 몬스터 행동에도 쓰이므로, 속도만 바꾸려면 `GameView.TICK_MS` 를 고친다.
- 엔딩에서 앱을 끄지 않고 화면을 누르면 스테이지 선택으로 돌아간다.
- 수정한 버그: 맵 끝에서 점프하면 종료됨 / 클리어 뒤 다음 판의 클리어 연출과 높이가 초기화되지 않음 / 왼쪽으로 떨어지면 몬스터를 못 밟음 / ANIMAL 왼쪽 그림 파일명 오타(LefttDie)
