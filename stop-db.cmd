@echo off
setlocal
set "PGROOT=%LOCALAPPDATA%\ShoppingMallPG17"
"%PGROOT%\pgsql\bin\pg_ctl.exe" stop -D "%PGROOT%\data" -m smart -W
if errorlevel 1 pause
