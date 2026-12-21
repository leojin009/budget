
## start.sh

chmod +x start.sh

/Users/leojin/Documents/leojin/budget/start.sh

或在项目目录下：./start.sh


和 bat 的一点区别
Windows 上是两个独立 cmd 窗口，日志直接打在窗口里。Mac 上脚本用 nohup 把前后端放在后台，避免你一按回车结束脚本就把子进程一起干掉；要看输出用：

tail -f logs/backend.log
tail -f logs/frontend.log
停止服务：kill $(cat logs/backend.pid)、kill $(cat logs/frontend.pid)（或 pkill -f spring-boot / npm run dev，按你本机情况来）。

若希望 双击 启动，可把 start.sh 复制为 start.command（内容相同），同样 chmod +x start.command，在 Finder 里双击即可在终端里运行。



## stop.sh
使用方式：

./stop.sh
若服务不是用 start.sh 起的、没有 pid 文件，脚本只会提示「无 PID 文件」，不会乱杀别的进程。那种情况需要你自己用 lsof -i :8080 / :5173 或 ps 去停。

## start.bat


## stop.bat
使用
在资源管理器中双击 stop.bat，或在项目目录下执行：

stop.bat若关不掉 前端 CMD 的标题有时会被 npm 改成别的，Frontend 可能匹配不到。
这时请手动关掉那两个黑色窗口，或在任务管理器里结束对应的 java.exe / node.exe。脚本末尾的说明里也写了这一点。
