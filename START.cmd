@echo off
chcp 65001 > nul
setlocal
cd /d "%~dp0"
echo AURELLE  ^|  http://127.0.0.1:8080
echo Дождитесь строки Started AurelleApplication и откройте адрес в браузере.
echo Для остановки нажмите Ctrl+C. Не запускайте одновременно из IntelliJ IDEA.
echo.
if not exist "release\aurelle.jar" (
    echo Готовая сборка не найдена. Запустите BUILD.cmd.
    pause
    exit /b 1
)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
java -Dfile.encoding=UTF-8 -jar "release\aurelle.jar" %*
if errorlevel 1 (
    echo.
    echo Не удалось запустить AURELLE. Проверьте Java 21, свободный порт и README.md.
    pause
    exit /b 1
)
endlocal
