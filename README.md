base on https://gitee.com/zhijiantianya/ruoyi-vue-pro

基于https://gitee.com/zhijiantianya/ruoyi-vue-pro改写的一款智能ERP管理系统

启动脚本如下：

```cmd
@echo off
chcp 65001 >nul
title FYE 启动器

echo ==============================
echo 🚀 正在启动 FYE 全套服务...
echo ==============================

:: ========= 配置区 =========
set FYE_ASSIST=.\fye-cli\cli-mcp-server\fyeAssist
set BACKEND_JAR=.\fye-cli\cli-server\target\cli-server.jar
set FRONTEND=.\fye-cli\cli-ui\fye-cli-admin

:: ========= 校验路径 =========
if not exist "%FYE_ASSIST%" (
  echo ❌ fyeAssist 目录不存在
  goto end
)

if not exist "%BACKEND_JAR%" (
  echo ❌ 后端 Jar 不存在
  goto end
)

if not exist "%FRONTEND%" (
  echo ❌ 前端目录不存在
  goto end
)

:: ========= 校验环境 =========
where node >nul 2>nul
if %errorlevel% neq 0 (
  echo ❌ 未检测到 Node.js
  goto end
)

where java >nul 2>nul
if %errorlevel% neq 0 (
  echo ❌ 未检测到 Java
  goto end
)

:: ========= 启动服务 =========

echo ▶ 启动 fyeAssist...
start "fyeAssist" cmd /k "cd /d %FYE_ASSIST% && npm run start"

timeout /t 2 >nul

echo ▶ 启动 后端服务...
start "Backend" cmd /k "chcp 65001 >nul && java -Dfile.encoding=UTF-8 -Dspring.output.ansi.enabled=never -jar %BACKEND_JAR%"

timeout /t 15 >nul

echo ▶ 启动 前端 UI...
start "Frontend" cmd /k "cd /d %FRONTEND% && npm run dev"

echo ==============================
echo ✅ 所有服务已启动
echo ==============================
echo 🔌 启动器窗口将自动关闭...
timeout /t 1 >nul

:: ========= 关闭当前窗口 =========
exit

:end
pause
```



