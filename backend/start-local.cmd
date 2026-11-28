@echo off
cd /d "%~dp0"
if exist "C:\Program Files\nodejs\node.exe" (
  set "NODE_EXE=C:\Program Files\nodejs\node.exe"
) else (
  set "NODE_EXE=node"
)
start "ZQMP Local Server" /min "%NODE_EXE%" start-local.mjs
