# my-matjip-archive

`docs/` 폴더의 기획 문서(PRD, IA, TRD, UC, DG)와 디자인 목업(콘셉트 비교, 확정안 네 화면), 그리고 안드로이드 앱 코드(`app/`, Kotlin + Jetpack Compose). 빌드·설치 방법은 docs/PLAN.md 2단계를 PC와 GitHub 양쪽에서 수정하고 자동으로 맞춥니다.

## 자동 동기화
- 윈도우 작업 스케줄러 `MatjipArchiveSync`가 5분마다 `sync.vbs` → `sync.ps1`을 실행합니다.
- 흐름: PC 변경 커밋 → GitHub 변경 가져오기 → GitHub로 올리기.
- 같은 줄을 양쪽에서 동시에 고쳐 충돌이 나면 PC 쪽 내용을 우선합니다.
- 기록은 `.sync.log`(깃에는 올라가지 않음)에 남습니다.
- 바로 맞추고 싶으면 `sync_now.bat`을 더블클릭하세요.
