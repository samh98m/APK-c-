@echo off
chcp 65001 >nul
echo ======================================================
echo   SalesERP Android APK Builder (Room + LAN Sync)
echo ======================================================
echo.
where gradle >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
  echo [!] Gradle is not installed globally in PATH.
  echo     Option A: Open this folder in Android Studio -> Build -> Build APK(s)
  echo     Option B: Push this folder to GitHub and download the APK from Actions tab.
  pause
  exit /b 1
)
call gradle assembleDebug
if %ERRORLEVEL% NEQ 0 (
  echo [!] APK build failed. Check Android SDK / JDK 17 setup.
  pause
  exit /b 1
)
echo.
echo [OK] APK Ready at:
echo     app\build\outputs\apk\debug\app-debug.apk
echo Copy this APK to your Android phone and install it!
pause