@echo off
echo Dang dong goi ticket-scanner-client...

if exist "mvnw.cmd" call .\mvnw.cmd clean package -q
if exist "..\mvnw.cmd" call ..\mvnw.cmd clean package -q

if not exist "target\ticket-scanner-client-1.0.0.jar" (
    echo [LOI] Khong tim thay file jar sau khi build. Kiem tra lai Maven!
    pause
    exit /b 1
)

echo Dang khoi dong 3 giao dien Client soat ve cung luc...
start "" javaw -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090 "Cong 1"
timeout /t 1 /nobreak >nul
start "" javaw -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090 "Cong 2"
timeout /t 1 /nobreak >nul
start "" javaw -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090 "Cong 3"