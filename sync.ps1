# my-matjip-archive <-> GitHub 자동 동기화
# 1) PC에서 바뀐 파일을 커밋  2) GitHub의 새 변경을 가져옴  3) GitHub로 올림
# 같은 부분을 양쪽에서 동시에 고쳐 충돌이 나면 PC 쪽 내용을 우선하고 .sync.log에 기록합니다.
$ErrorActionPreference = 'Continue'
$repo = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $repo
$log = Join-Path $repo '.sync.log'
$env:GIT_TERMINAL_PROMPT = '0'

function Log($msg) {
    "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') $msg" | Add-Content -Encoding utf8 $log
}
# 로그가 너무 길어지면 최근 300줄만 남김
if ((Test-Path $log) -and ((Get-Content $log).Count -gt 400)) {
    Get-Content $log | Select-Object -Last 300 | Set-Content -Encoding utf8 $log
}

# 1. PC에서 바뀐 파일 커밋
git add -A 2>$null
$changes = git status --porcelain
if ($changes) {
    $stamp = Get-Date -Format 'yyyy-MM-dd HH:mm'
    git commit -q -m "PC update $stamp" 2>$null
    Log "PC 변경 커밋: $(($changes | Measure-Object).Count)개 파일"
}

# 2. 원격(GitHub) 연결 확인
$remote = git remote get-url origin 2>$null
if (-not $remote) { Log "원격 저장소(origin)가 없어 건너뜀"; exit 0 }

git fetch -q origin 2>$null
if ($LASTEXITCODE -ne 0) { Log "fetch 실패 (인터넷/인증 확인)"; exit 1 }

# 3. GitHub 쪽 변경을 PC에 반영
git rev-parse --verify -q origin/main 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) {
    $before = git rev-parse HEAD
    git rebase -q origin/main 2>$null
    if ($LASTEXITCODE -ne 0) {
        git rebase --abort 2>$null
        git merge -q -X ours origin/main -m "Merge GitHub changes (PC wins on conflict)" 2>$null
        Log "충돌 발생: PC 내용을 우선해 병합함"
    }
    $after = git rev-parse HEAD
    if ($before -ne $after) { Log "GitHub 변경 반영" }
}

# 4. GitHub로 올림
$ahead = git rev-list --count "origin/main..HEAD" 2>$null
if (-not $ahead -or $ahead -ne '0') {
    git push -q -u origin main 2>$null
    if ($LASTEXITCODE -eq 0) { Log "GitHub로 push 완료" } else { Log "push 실패 (인터넷/인증 확인)"; exit 1 }
}
exit 0
