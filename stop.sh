#!/usr/bin/env bash
ROOT="$(cd "$(dirname "$0")" && pwd)"
LOG_DIR="$ROOT/logs"

# 先停子进程再停父进程，避免遗留 Java / Node
kill_tree_term() {
  local pid=$1
  [[ "$pid" =~ ^[0-9]+$ ]] || return 0
  local c
  for c in $(pgrep -P "$pid" 2>/dev/null); do
    kill_tree_term "$c"
  done
  kill -TERM "$pid" 2>/dev/null || true
}

kill_tree_kill() {
  local pid=$1
  [[ "$pid" =~ ^[0-9]+$ ]] || return 0
  local c
  for c in $(pgrep -P "$pid" 2>/dev/null); do
    kill_tree_kill "$c"
  done
  kill -KILL "$pid" 2>/dev/null || true
}

stop_from_file() {
  local label=$1
  local file=$2

  if [[ ! -f "$file" ]]; then
    echo "[$label] 无 PID 文件（可能未用 start.sh 启动）: $file"
    return 0
  fi

  local pid
  pid=$(tr -d ' \t\r\n' <"$file")
  if [[ -z "$pid" || ! "$pid" =~ ^[0-9]+$ ]]; then
    echo "[$label] PID 无效，已忽略: $file"
    rm -f "$file"
    return 0
  fi

  if ! kill -0 "$pid" 2>/dev/null; then
    echo "[$label] 进程 $pid 已不存在，清理 PID 文件"
    rm -f "$file"
    return 0
  fi

  echo "[$label] 正在停止 PID $pid（含子进程）..."
  kill_tree_term "$pid"
  sleep 2
  if kill -0 "$pid" 2>/dev/null; then
    echo "[$label] 仍在运行，发送 SIGKILL..."
    kill_tree_kill "$pid"
  fi
  rm -f "$file"
  echo "[$label] 已处理"
}

echo "========================================"
echo "  财务预算管理系统 - 停止服务"
echo "========================================"

stop_from_file "后端" "$LOG_DIR/backend.pid"
stop_from_file "前端" "$LOG_DIR/frontend.pid"

echo "完成。"
