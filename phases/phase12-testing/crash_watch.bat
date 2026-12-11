@echo off
REM Phase 12: during the long run, save crash logs and the screening role every 10 minutes (phone on USB).
if not exist logs mkdir logs
:loop
for /f "tokens=1-3 delims=/:. " %%a in ("%time%") do set T=%%a%%b
adb logcat -b crash -d > logs\crash_%date:~-4%%date:~3,2%%date:~0,2%_%T%.txt
adb shell dumpsys role | findstr /i "CALL_SCREENING phishguard" >> logs\role_check.txt
adb shell dumpsys battery | findstr /i "level" >> logs\battery.txt
timeout /t 600 >nul
goto loop
