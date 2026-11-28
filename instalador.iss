[Setup]
AppId=FacturaDIAN
AppName=Tilinko
AppVersion=2.0
DefaultDirName={localappdata}\Programs\FacturaDIAN
PrivilegesRequired=lowest
OutputDir=target
OutputBaseFilename=Tilinko_Instalador
SetupIconFile=icono.ico
[Languages]
Name: "es"; MessagesFile: "compiler:Languages\Spanish.isl"
[InstallDelete]
Type: files; Name: "{autodesktop}\FacturaDIAN.lnk"
Type: files; Name: "{autoprograms}\FacturaDIAN.lnk"
Type: files; Name: "{app}\Iniciar_FacturaDIAN.bat"
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"
[Files]
Source: "target\paquete\FacturaDIAN\*"; DestDir: "{app}"; Flags: recursesubdirs ignoreversion
Source: "icono.ico"; DestDir: "{app}"
[Icons]
Name: "{autodesktop}\Tilinko"; Filename: "{app}\Iniciar_Tilinko.bat"; WorkingDir: "{app}"; IconFilename: "{app}\icono.ico"
Name: "{autoprograms}\Tilinko"; Filename: "{app}\Iniciar_Tilinko.bat"; WorkingDir: "{app}"; IconFilename: "{app}\icono.ico"
