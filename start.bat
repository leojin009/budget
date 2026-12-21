@echo off
set "ROOT=%~dp0"
cd /d "%ROOT%"

echo ========================================
echo   财务预算管理系统 - 启动中
echo ========================================
echo 项目目录: %ROOT%
echo.

echo [1/3] 启动后端...
start "Backend" cmd /k "cd /d %ROOT%backend && mvn spring-boot:run"
if errorlevel 1 (echo 启动后端失败 & pause & exit /b 1)

echo 等待 20 秒...
timeout /t 20 /nobreak >nul

echo [2/3] 启动前端...
start "Frontend" cmd /k "cd /d %ROOT%frontend && npm run dev"
if errorlevel 1 (echo 启动前端失败 & pause & exit /b 1)

echo 等待 8 秒...
timeout /t 8 /nobreak >nul

echo [3/3] 打开浏览器...
start http://localhost:5173

echo.
echo 已启动。请勿关闭 Backend 和 Frontend 窗口。
echo 前端: http://localhost:5173  后端: http://localhost:8080
echo.
pause
