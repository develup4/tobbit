# 토빗의 뜻밖의 여정 (Tobbit)

알파벳 몬스터를 밟으며 영어 단어를 익히는 어린이용 교육 게임입니다.

**[▶ 브라우저에서 바로 하기](https://develup4.github.io/tobbit/)** (아이폰, 안드로이드, PC)

![image](https://user-images.githubusercontent.com/8960704/223720456-e647bba7-9dd8-43af-917f-8e7df6242e2f.jpeg)

## 소개

고액의 영어 선행학습을 받지 못하는 어린이들도 영어에 흥미를 가질 수 있기를, 그리고 게임의 순기능을 보여줄 수 있기를 바라며 만들었습니다.

주인공 토끼 `토빗`은 여자친구의 "I love you"라는 말을 알아듣지 못해 영어 공부를 하러 모험을 떠납니다. 몬스터는 영어 단어의 첫 글자 모양이고, 슈퍼마리오처럼 **밟으면 단어 전체가 표시되면서 발음과 한글 뜻이 음성으로 나옵니다.**

- 스테이지 4개: FRUIT, COLOR, ANIMAL, FASHION
- 제한시간 3분 안에 모든 몬스터를 밟으면 클리어
- 몬스터에게 세 번 부딪히면 게임 오버, 당근을 먹으면 체력 회복
- 웹 버전은 밟은 단어의 뜻을 글자로도 보여주고, 깨고 나면 만난 단어를 다시 들려줍니다

🎉 서울어코드 소프트웨어 경진대회 **최우수상**

## 실행 방법

| 플랫폼 | 방법 |
|---|---|
| 웹 | https://develup4.github.io/tobbit/ 접속 |
| 안드로이드 5.0 이상 | [`android/`](android) 에서 APK를 빌드해 설치 |
| 윈도우 | 저장소를 받아 [`win32/target/Tobbit.exe`](win32/target) 실행 (같은 폴더의 `Image`, `Sound`, `Script` 필요) |

### 조작

| | 이동 | 점프 | 선택 | 일시정지 |
|---|---|---|---|---|
| 터치 (웹, 안드로이드) | ◀ ▶ 버튼 | ▲ 버튼 | 화면 터치 | 오른쪽 위 버튼 |
| 키보드 (웹) | ← → | Space | Enter | Esc |
| 키보드 (윈도우) | ← → | Space | Enter | 없음 |

통나무 위로는 이동하지 않고 제자리에서 점프해야 올라갈 수 있습니다.

## 폴더 구조

```
tobbit/
├── original/       2026-12-29까지의 원본 그대로 (고치지 않음, 아래 "원본 보관" 참고)
├── win32/        원본 윈도우 버전 (C++, WinAPI)
│   ├── src/          소스 코드
│   ├── target/       실행 파일과 실행에 필요한 이미지, 소리, 스테이지
│   ├── resources/    그림 원본
│   └── documents/    UML 설계 문서
├── android/      안드로이드 버전 (Java)
└── web/          웹 버전 (JavaScript, Canvas)
```

안드로이드와 웹 버전은 원본의 게임 규칙과 리소스를 옮겨 만든 것입니다. 자세한 내용은 [win32](win32/README.md), [android](android/README.md), [web](web/README.md) 문서를 참고하세요.

웹 페이지는 `gh-pages` 브랜치에서 배포됩니다. `web/` 을 고친 뒤 `scripts/deploy_web.sh` 를 실행하면 그 브랜치에 반영됩니다.

## 원본 보관
[`original/`](original)은 2026년 12월 29일까지 손으로 작성한 코드와 README를 한 글자도 바꾸지 않고 보관한 곳입니다. 원래 README는 [`original/README.md`](original/README.md)에 있고, 원본의 마지막 커밋은 `a45b1f3`입니다. 이 폴더가 조금이라도 바뀌면 `Protect original` 검사(`.github/workflows/protect-original.yml`)가 실패하고, `CODEOWNERS`로 저장소 주인의 리뷰가 필요하게 해 두었습니다. 새로 고칠 것은 바깥 폴더에 만드세요.

## License

MIT license
