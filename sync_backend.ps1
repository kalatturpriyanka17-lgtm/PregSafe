# PregSafe Backend Sync Script
$ProjectBackend = "c:\Users\Admin\AndroidStudioProjects\MyApplication\php_backend"
$XamppBackend = "C:\xampp\htdocs\php_backend"

if (-not (Test-Path $ProjectBackend)) {
    Write-Host "ERROR: Project backend folder not found!" -ForegroundColor Red
    exit
}

if (-not (Test-Path $XamppBackend)) {
    New-Item -ItemType Directory -Path $XamppBackend -Force | Out-Null
}

$phpFiles = Get-ChildItem -Path $ProjectBackend -Filter "*.php"
foreach ($file in $phpFiles) {
    Copy-Item -Path $file.FullName -Destination $XamppBackend -Force
}

Write-Host "Sync Complete! Copied PHP files to $XamppBackend" -ForegroundColor Green
