@echo off
echo ==========================================
echo  PregSafe Backend Sync to XAMPP
echo ==========================================
echo.

REM Define paths
set PROJECT_BACKEND=c:\Users\Admin\AndroidStudioProjects\MyApplication\php_backend
set XAMPP_BACKEND=C:\xampp\htdocs\php_backend

echo [1/3] Checking if XAMPP backend folder exists...
if not exist "%XAMPP_BACKEND%" (
    echo Creating XAMPP backend folder...
    mkdir "%XAMPP_BACKEND%"
)

echo [2/3] Syncing PHP files...
xcopy "%PROJECT_BACKEND%\*.php" "%XAMPP_BACKEND%\" /Y /Q
echo    - PHP files copied

echo [3/3] Syncing PHPMailer folder...
if exist "%PROJECT_BACKEND%\PHPMailer" (
    xcopy "%PROJECT_BACKEND%\PHPMailer" "%XAMPP_BACKEND%\PHPMailer\" /E /Y /Q
    echo    - PHPMailer folder copied
) else (
    echo    - No PHPMailer folder found (skipping)
)

echo.
echo ==========================================
echo  Sync Complete! 
echo ==========================================
echo.
echo All PHP backend files have been copied to:
echo %XAMPP_BACKEND%
echo.
echo You can now test your API endpoints!
echo.
pause
