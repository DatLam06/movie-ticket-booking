@echo off
chcp 65001 >nul
echo Dang dong goi ticket-scanner-client...

if exist "mvnw.cmd" (
    call .\mvnw.cmd clean package -q
) else if exist "..\mvnw.cmd" (
    call ..\mvnw.cmd clean package -q
) else (
    call mvn clean package -q
)

if not exist "target\ticket-scanner-client-1.0.0.jar" (
    echo [LOI] Khong tim thay file jar sau khi build. Kiem tra lai Maven!
    pause
    exit /b 1
)

echo Dang khoi dong 3 Client soat ve cung luc...
start "CineVerse Scanner - Client 1" cmd /k "chcp 65001 >nul && java -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090"
start "CineVerse Scanner - Client 2" cmd /k "chcp 65001 >nul && java -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090"
start "CineVerse Scanner - Client 3" cmd /k "chcp 65001 >nul && java -Dfile.encoding=UTF-8 -jar target\ticket-scanner-client-1.0.0.jar 127.0.0.1 9090"