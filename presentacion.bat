@echo off
chcp 65001 >nul
title Presentacion SSOMA

rem ===== Rutas (cambiar aqui si se mueven las carpetas) =====
set "ADB=C:\Users\DevLady\AppData\Local\Android\Sdk\platform-tools\adb.exe"
set "SCRCPY=C:\Users\DevLady\scrcpy-descarga\scrcpy-win64-v5.0.1\scrcpy.exe"
set "BACKEND=%~dp0ssoma-backend"

echo.
echo  ===== PRESENTACION SSOMA =====
echo.

rem 1) Servidor: si nada escucha en el puerto 3000, lo enciende en otra ventana
netstat -ano | findstr ":3000 " | findstr "LISTENING" >nul
if errorlevel 1 (
    echo  [1/4] Encendiendo el servidor...
    start "Servidor SSOMA" cmd /k "cd /d "%BACKEND%" && npm run dev"
    timeout /t 8 /nobreak >nul
) else (
    echo  [1/4] El servidor ya esta encendido.
)

rem 2) Celular: espera a que este conectado por USB
echo  [2/4] Esperando el celular por USB (acepta "Depuracion USB" si aparece)...
"%ADB%" -d wait-for-device
echo        Celular conectado.

rem 3) Conexion celular -> servidor: se reaplica cada 3 s por si el cable se mueve
echo  [3/4] Activando la conexion del celular con el servidor...
start "Conexion celular SSOMA (no cerrar)" /min cmd /c "for /l %%i in (0,0,1) do ("%ADB%" -d reverse tcp:3000 tcp:3000 >nul 2>&1 & timeout /t 3 /nobreak >nul)"

rem 4) Pantalla del celular en la laptop + dashboard en el navegador
echo  [4/4] Abriendo la pantalla del celular y el dashboard...
start "" "http://localhost:3000/admin"
start "Celular SSOMA" /d "%~dp0" cmd /c "set "ADB=%ADB%" && "%SCRCPY%" --select-usb --window-title="App SSOMA" --stay-awake"

echo.
echo  Listo. Puedes cerrar esta ventana.
echo  (No cierres "Servidor SSOMA" ni "Conexion celular SSOMA".)
echo.
pause
