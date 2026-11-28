[Setup]
AppId=FacturaDIAN
AppName=FacturaDIAN
AppVersion=2.0
DefaultDirName={localappdata}\Programs\FacturaDIAN
PrivilegesRequired=lowest
OutputDir=target
OutputBaseFilename=FacturaDIAN_Instalador
SetupIconFile=icono.ico
[Languages]
Name: "es"; MessagesFile: "compiler:Languages\Spanish.isl"
[InstallDelete]
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"
[Files]
Source: "target\paquete\FacturaDIAN\*"; DestDir: "{app}"; Flags: recursesubdirs ignoreversion
Source: "icono.ico"; DestDir: "{app}"
[Icons]
Name: "{autodesktop}\FacturaDIAN"; Filename: "{app}\Iniciar_FacturaDIAN.bat"; WorkingDir: "{app}"; IconFilename: "{app}\icono.ico"
Name: "{autoprograms}\FacturaDIAN"; Filename: "{app}\Iniciar_FacturaDIAN.bat"; WorkingDir: "{app}"; IconFilename: "{app}\icono.ico"
