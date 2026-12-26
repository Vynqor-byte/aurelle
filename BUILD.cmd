@echo off
chcp 65001 > nul
setlocal
cd /d "%~dp0"
where mvn.cmd >nul 2>nul
if errorlevel 1 (
    call mvnw.cmd -B -ntp package
) else (
    call mvn.cmd -B -ntp package
)
if errorlevel 1 goto failed
if not exist "release" mkdir "release"
copy /y "target\aurelle.jar" "release\aurelle.jar" >nul
if errorlevel 1 goto failed
echo Сборка обновлена. Запустите START.cmd.
exit /b 0
:failed
echo Сборка не завершена. Закройте запущенный JAR и проверьте сообщения выше.
pause
exit /b 1
