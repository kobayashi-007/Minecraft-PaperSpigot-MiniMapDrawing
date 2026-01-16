@echo off
REM 快速打包 MiniMapDrawing 插件
mvn clean package
if %errorlevel% neq 0 (
  echo 构建失败
  exit /b %errorlevel%
)
echo 构建成功！JAR 位于 target\MiniMapDrawing-1.0.0.jar
pause
