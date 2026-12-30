# 토빗의 뜻밖의 여정 (윈도우 원본)

C++ 와 WinAPI(GDI)로 만든 원본입니다.

## 실행

`target/Tobbit.exe` 를 실행합니다. 이미지와 소리를 상대 경로로 읽으므로 exe 만 따로 옮기면 동작하지 않습니다.

## 구조

<img width="800" alt="클래스 구조" src="https://user-images.githubusercontent.com/8960704/223720788-873337c6-ac89-48b2-a369-70516799b45e.png">

| 역할 | 파일 (`src/`) |
|---|---|
| 시작점, 메인 루프 | `Tobbit.cpp`, `CGame` |
| 화면 | `CScene` ← `CTitle`, `CStageSelect`, `CPlay`, `CEnding` |
| 캐릭터 | `CGameObject`, `CCharacter` ← `CHero`, `CMonster` |
| 캐릭터 동작 | `CActionDicider`, `CCharacter.cpp` 의 액션 클래스들 |
| 몬스터 인공지능 | `CMonsterAI` ← `CCowardly` |
| 맵, 아이템, 화면 표시 | `CGameMap`, `CItem`, `CGameUI` |
| 키 입력 | `CInputListener` |

Visual Studio 프로젝트 파일은 저장소에 없습니다. 직접 빌드하려면 Win32 프로젝트를 새로 만들어 `src/` 의 파일을 추가하고, 작업 디렉터리를 `target/` 으로 지정해야 합니다.

## 스테이지 파일

`target/Script/1.tsr` ~ `4.tsr` 은 텍스트 파일이며 순서는 다음과 같습니다.

1. 단어 수와 단어 목록
2. 맵 너비 (타일 수)
3. 3층, 2층, 1층의 타일. `0` 빈 칸, `1` 통나무, `2` 당근, `3` 이상은 단어 목록 순서대로의 몬스터
