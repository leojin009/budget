#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

echo "========================================"
echo "  财务预算管理系统 - 启动中"
echo "========================================"
echo "项目目录: $ROOT"
echo

mkdir -p "$ROOT/logs"

echo "[1/3] 启动后端..."
nohup bash -c "cd \"${ROOT}/backend\" && mvn spring-boot:run" >>"$ROOT/logs/backend.log" 2>&1 &
echo $! >"$ROOT/logs/backend.pid"
echo "  日志: $ROOT/logs/backend.log  PID: $(cat "$ROOT/logs/backend.pid")"

echo "等待 20 秒..."
sleep 20

echo "[2/3] 启动前端..."
nohup bash -c "cd \"${ROOT}/frontend\" && npm run dev" >>"$ROOT/logs/frontend.log" 2>&1 &
echo $! >"$ROOT/logs/frontend.pid"
echo "  日志: $ROOT/logs/frontend.log  PID: $(cat "$ROOT/logs/frontend.pid")"

echo "等待 8 秒..."
sleep 8

echo "[3/3] 打开浏览器..."
open "http://localhost:5173"

echo
echo "已启动。后端与前端在后台运行，可用以下命令查看日志:"
echo "  tail -f \"$ROOT/logs/backend.log\""
echo "  tail -f \"$ROOT/logs/frontend.log\""
echo "前端: http://localhost:5173  后端: http://localhost:8080"
echo
read -r -p "按回车键关闭本窗口（服务继续在后台运行）..." || true
