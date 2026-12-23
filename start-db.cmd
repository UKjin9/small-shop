@echo off
setlocal
set "PGROOT=%LOCALAPPDATA%\ShoppingMallPG17"
"%PGROOT%\pgsql\bin\pg_ctl.exe" status -D "%PGROOT%\data" >nul 2>&1
if not errorlevel 1 exit /b 0
"%PGROOT%\pgsql\bin\pg_ctl.exe" start -D "%PGROOT%\data" -l "%PGROOT%\postgres.log" -w
if errorlevel 1 pause
