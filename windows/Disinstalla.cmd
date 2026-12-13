@echo off
setlocal
set "dest=%LOCALAPPDATA%\Programs\WeRadyus"
echo Chiudi WeRadyus. I preferiti e i download saranno conservati.
choice /m "Rimuovere WeRadyus" /c SN
if errorlevel 2 exit /b
if exist "%dest%\WeRadyus.exe" del "%dest%\WeRadyus.exe"
if exist "%dest%\WeRadyus.exe" (echo Chiudi il programma e riprova & pause & exit /b 1)
powershell.exe -NoProfile -Command "$w=New-Object -ComObject WScript.Shell; foreach($p in 'Desktop','Programs'){ $f=Join-Path ($w.SpecialFolders.Item($p)) 'WeRadyus.lnk'; if((Test-Path -LiteralPath $f) -and ($w.CreateShortcut($f).TargetPath -eq (Join-Path $env:dest 'WeRadyus.exe'))){Remove-Item -LiteralPath $f} }"
echo Dati conservati in "%dest%"
pause
