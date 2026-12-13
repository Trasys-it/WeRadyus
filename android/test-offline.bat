@echo off
setlocal
set "KIT=C:\AndroidBuildKitV2"
set "GRADLE=%KIT%\gradle-9.6.0\bin\gradle.bat"
set "GRADLE_USER_HOME=%KIT%\gradle-user-home"
set "ANDROID_HOME=C:\AndroidSDK"
set "ANDROID_SDK_ROOT=C:\AndroidSDK"

echo === Test realmente offline ===
call "%GRADLE%" --offline --no-daemon clean assembleDebug
if errorlevel 1 exit /b %errorlevel%

echo.
echo SUCCESSO: build Gradle offline completata.
echo APK: app\build\outputs\apk\debug\app-debug.apk
endlocal
