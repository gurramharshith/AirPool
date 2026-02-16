@echo off
echo ========================================
echo   AirPool - Clean Start Script
echo ========================================
echo.

echo [1/4] Stopping and removing old containers...
docker compose down --remove-orphans
echo.

echo [2/4] Removing old container names if still stuck...
docker rm -f airpool-postgres airpool-redis airpool-backend 2>nul
echo.

echo [3/4] Creating the network if it doesn't exist...
docker network create airpool-network 2>nul
echo.

echo [4/4] Building and starting all services...
docker compose up --build

echo.
echo Done! App running at http://localhost:8080
echo Swagger UI at   http://localhost:8080/swagger-ui.html
pause
