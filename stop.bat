@echo off
echo ========================================
echo   AirPool - Stop and Clean Script
echo ========================================
echo.

echo Stopping all containers...
docker compose down --remove-orphans

echo Removing named containers if still present...
docker rm -f airpool-postgres airpool-redis airpool-backend 2>nul

echo Done! All AirPool containers stopped and removed.
pause
