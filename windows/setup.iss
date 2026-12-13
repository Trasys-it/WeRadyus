[Setup]
SetupIconFile=WeRadyus.ico
AppId=TRASYS.WeRadyus
AppName=WeRadyus
AppPublisher=TRASYS
AppVersion=0.1.2 Beta
VersionInfoVersion=0.1.2.0
DefaultDirName={localappdata}\Programs\WeRadyus
DisableDirPage=yes
PrivilegesRequired=lowest
MinVersion=10.0
OutputDir=out
OutputBaseFilename=WeRadyus-Setup-0.1.2-beta
UninstallDisplayIcon={app}\WeRadyus.exe
Compression=lzma2
[Languages]
Name: "it"; MessagesFile: "compiler:Languages\Italian.isl"
[Tasks]
Name: "desktopicon"; Description: "Crea un collegamento sul desktop"
[Files]
Source: "WeRadyus.ico"; DestDir: "{app}"; Flags: ignoreversion
Source: "WeRadyus.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\LICENSE"; DestDir: "{app}"; DestName: "LICENSE.txt"
Source: "Leggimi.txt"; DestDir: "{app}"
[Icons]
Name: "{userprograms}\WeRadyus"; Filename: "{app}\WeRadyus.exe"
Name: "{userdesktop}\WeRadyus"; Filename: "{app}\WeRadyus.exe"; Tasks: desktopicon
[Run]
Filename: "{app}\WeRadyus.exe"; Description: "Avvia WeRadyus"; Flags: nowait postinstall skipifsilent
