@echo off
setlocal
set "ROOT=%~dp0"
cd /d "%ROOT%"

echo ========================================
echo   财务预算管理系统 - 停止服务
echo ========================================
echo 项目目录: %ROOT%
echo.

echo [1/2] 停止 Backend（窗口标题含 Backend 的 CMD 及其子进程）...
taskkill /FI "WINDOWTITLE eq *Backend*" /T /F >nul 2>&1

echo [2/2] 停止 Frontend（窗口标题含 Frontend 的 CMD 及其子进程）...
taskkill /FI "WINDOWTITLE eq *Frontend*" /T /F >nul 2>&1

echo.
echo 已执行 taskkill。若前端窗口标题被 npm 改掉导致未匹配，请手动关闭对应 CMD 窗口，
echo 或在任务管理器中结束 java.exe（后端）与 node.exe（前端）。
echo.
pause
