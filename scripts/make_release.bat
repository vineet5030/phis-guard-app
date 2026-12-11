@echo off
REM PhishGuard: build the signed release APK and print its SHA-256.
REM First run creates the signing key (phishguard-release.jks) and keystore.properties.
REM BACK UP both files: without them you can never ship an update to the same app.
REM Never commit them (they are git-ignored).
setlocal
cd /d "%~dp0\.."
if exist keystore.properties goto build
if "%PGPASS%"=="" set /p PGPASS=Choose a keystore password, at least 6 characters: 
"%JAVA_HOME%\bin\keytool" -genkeypair -keystore phishguard-release.jks -alias phishguard -keyalg RSA -keysize 2048 -validity 10000 -storepass "%PGPASS%" -keypass "%PGPASS%" -dname "CN=PhishGuard AI, O=PhishGuard, C=IN"
if errorlevel 1 exit /b 1
> keystore.properties echo storeFile=phishguard-release.jks
>> keystore.properties echo storePassword=%PGPASS%
>> keystore.properties echo keyAlias=phishguard
>> keystore.properties echo keyPassword=%PGPASS%
:build
call gradlew.bat :composeApp:assembleRelease
if errorlevel 1 exit /b 1
if not exist release mkdir release
copy /y composeApp\build\outputs\apk\release\composeApp-release.apk release\PhishGuard-AI.apk >nul
certutil -hashfile release\PhishGuard-AI.apk SHA256 > release\PhishGuard-AI.apk.sha256.txt
type release\PhishGuard-AI.apk.sha256.txt
echo Signed APK: release\PhishGuard-AI.apk
endlocal
