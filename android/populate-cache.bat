@echo off
setlocal
set "KIT=C:\AndroidBuildKitV2"
set "GRADLE=%KIT%\gradle-9.6.0\bin\gradle.bat"
set "GRADLE_USER_HOME=%KIT%\gradle-user-home"
set "ANDROID_HOME=C:\AndroidSDK"
set "ANDROID_SDK_ROOT=C:\AndroidSDK"

if not exist "%GRADLE%" (
  echo ERRORE: Gradle non trovato in %GRADLE%
  exit /b 1
)

echo === Popolamento cache online ===
call "%GRADLE%" --no-daemon --refresh-dependencies clean assembleDebug
if errorlevel 1 exit /b %errorlevel%

echo.
echo Cache popolata in: %GRADLE_USER_HOME%
echo APK: app\build\outputs\apk\debug\app-debug.apk
endlocal
