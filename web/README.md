# 토빗의 뜻밖의 여정 (웹)

아이폰 사파리, 안드로이드, PC 브라우저에서 바로 실행되는 버전. 빌드 과정과 외부 라이브러리가 없다.

- 실행: 이 폴더에서 `python3 -m http.server` 후 http://localhost:8000 (파일을 직접 열면 동작하지 않는다)
- 배포: `index.html`, `game.js`, `web.js`, `words.js`, `manifest.webmanifest`, `assets/`, `icons/` 를 `gh-pages` 브랜치 최상위에 올리면 https://develup4.github.io/tobbit/ 에 반영된다
- `game.js` 게임 로직 (android/ 와 규칙이 같다), `web.js` 그리기·소리·입력·결과 화면, `words.js` 단어의 뜻과 보여 줄 철자
- 깬 시간은 브라우저에만 남는다. 깨고 나면 만난 단어를 다시 듣고 바로 다음 스테이지로 갈 수 있다
- 테스트: 저장소 최상위에서 `node --test "tests/*.test.mjs"`
- `tools/build_assets.py` 는 android 의 assets 와 `win32/target` 으로 `assets/`, `icons/` 를 다시 만든다 (`icons/preview.png` 제외)
- 폰을 세로로 들면 화면을 90도 돌려 그린다
- 엔딩에는 팀 소개와 이름만 나온다
