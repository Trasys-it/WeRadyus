$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
[IO.File]::WriteAllBytes("$PSScriptRoot\WeRadyus.ico",[Convert]::FromBase64String((Get-Content icon.b64 -Raw)))
$net = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319"
$refs = "${env:ProgramFiles(x86)}\Reference Assemblies\Microsoft\Framework\.NETFramework\v4.8"
$libs = 'PresentationCore','PresentationFramework','WindowsBase','System.Xaml','System.Web.Extensions','System.Xml.Linq','System.Xml','System.Core','System','mscorlib' | ForEach-Object { "/reference:$refs\$_.dll" }
& "$net\csc.exe" /noconfig /nostdlib /target:winexe /optimize+ /out:WeRadyus.exe /win32icon:WeRadyus.ico @libs WeRadyus.cs Audio.cs
if ($LASTEXITCODE) {throw 'Compilation failed'}
$iscc = "${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe"
if (!(Test-Path $iscc) -and $env:GITHUB_ACTIONS -eq 'true') { choco install innosetup --version=6.4.3 -y --no-progress }
if (!(Test-Path $iscc)) {throw 'Inno Setup 6 required'}
& $iscc setup.iss
if ($LASTEXITCODE) {throw 'Setup build failed'}
function Test-ProcessExit($file,$arguments) {
  $proc = Start-Process $file -ArgumentList $arguments -PassThru
  if (!$proc.WaitForExit(60000)) { $proc.Kill(); throw "Timeout $file" }
  if ($proc.ExitCode -ne 0) { throw "Failed $file ($($proc.ExitCode))" }
}
if ($env:GITHUB_ACTIONS -ne 'true') {return}
$dir = "$env:LOCALAPPDATA\Programs\WeRadyus"
$exe = Get-Item out\WeRadyus-Setup-0.1.2-beta.exe
Test-ProcessExit $exe.FullName '/VERYSILENT /SUPPRESSMSGBOXES /NORESTART'
try { Test-ProcessExit "$dir\WeRadyus.exe" '--smoke-test' } finally { Get-Content "$dir\WeRadyus.log" -ErrorAction SilentlyContinue }
$trace = Get-Content "$dir\WeRadyus.log" -Raw
Write-Host $trace
if ($trace -notmatch "OPEN RADIO" -or $trace -notmatch "OPEN PODCAST" -or $trace -notmatch "PROBE OK" -or $trace -notmatch "PLAYER ") {throw "Player probe failed"}
if (!(Test-Path "$dir\Download")) {throw 'Missing download directory'}
Set-Content "$dir\Download\probe.txt" 'test'
Test-ProcessExit "$dir\unins000.exe" '/VERYSILENT /NORESTART'
if ((Test-Path "$dir\WeRadyus.exe") -or !(Test-Path "$dir\Download\probe.txt")) {throw 'Uninstall check failed'}
$hash = (Get-FileHash $exe.FullName).Hash.ToLowerInvariant()
"$hash  $($exe.Name)" | Set-Content out\SHA256SUMS.txt -Encoding ascii
Write-Host "SHA256 $hash"
