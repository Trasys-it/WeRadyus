@echo off
setlocal
cd /d "%~dp0"
set "dest=%LOCALAPPDATA%\Programs\WeRadyus"
set "net=%SystemRoot%\Microsoft.NET\Framework64\v4.0.30319"
if not exist "%net%\csc.exe" set "net=%SystemRoot%\Microsoft.NET\Framework\v4.0.30319"
if not exist "%dest%" mkdir "%dest%"
echo WeRadyus per Windows - compilazione e installazione in corso
powershell -NoProfile -Command "[IO.File]::WriteAllBytes((Join-Path $env:dest WeRadyus.ico),[Convert]::FromBase64String((Get-Content icon.b64 -Raw)))"
"%net%\csc.exe" /nologo /target:winexe /platform:anycpu /optimize+ /out:"%dest%\WeRadyus.exe" /r:"%net%\WPF\PresentationCore.dll" /r:"%net%\WPF\PresentationFramework.dll" /r:"%net%\WPF\WindowsBase.dll" /r:System.Xaml.dll /r:System.Web.Extensions.dll /r:System.Xml.Linq.dll /win32icon:"%dest%\WeRadyus.ico" WeRadyus.cs Audio.cs
if errorlevel 1 goto failed
copy /y "Disinstalla.cmd" "%dest%\" >nul
if errorlevel 1 goto failed
powershell.exe -NoProfile -Command "$ErrorActionPreference='Stop'; $w=New-Object -ComObject WScript.Shell; foreach($p in 'Desktop','Programs'){ $s=$w.CreateShortcut((Join-Path ($w.SpecialFolders.Item($p)) 'WeRadyus.lnk')); $s.TargetPath=Join-Path $env:dest 'WeRadyus.exe'; $s.WorkingDirectory=$env:dest; $s.Save() }"
if errorlevel 1 goto failed
start "" "%dest%\WeRadyus.exe"
exit /b 0
:failed
echo Installazione incompleta. Chiudi WeRadyus e verifica .NET Framework 4.8.
pause
exit /b 1
