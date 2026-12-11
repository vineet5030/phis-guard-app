@echo off
REM After scripts\make_release.bat: copy the signed APK into the page and write its SHA-256 into index.html.
setlocal
set ROOT=%~dp0..\..
if not exist "%ROOT%\release\PhishGuard-AI.apk" (echo Run scripts\make_release.bat first & exit /b 1)
copy /y "%ROOT%\release\PhishGuard-AI.apk" "%~dp0download-page\PhishGuard-AI.apk" >nul
for /f "skip=1 tokens=* delims=" %%h in ('certutil -hashfile "%~dp0download-page\PhishGuard-AI.apk" SHA256') do if not defined SHA set SHA=%%h
set SHA=%SHA: =%
powershell -NoProfile -Command "(Get-Content '%~dp0download-page\index.html') -replace 'PASTE_SHA256_HERE|[0-9a-f]{64}', '%SHA%' | Set-Content '%~dp0download-page\index.html'"
echo SHA-256: %SHA%
echo Open download-page\index.html, or deploy the folder (e.g. Firebase Hosting or GitHub Pages).
endlocal
