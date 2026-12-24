@echo off
chcp 65001 >nul
echo 동기화 중...
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0sync.ps1"
echo.
echo --- 최근 기록 ---
powershell.exe -NoProfile -Command "Get-Content -Encoding utf8 "%~dp0.sync.log" | Select-Object -Last 5"
pause
