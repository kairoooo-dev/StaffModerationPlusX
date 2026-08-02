@echo off
cd /d "%~dp0"

if not exist ".git" (
    echo Initializing git repository...
    git init
    git remote add origin https://github.com/kairoooo-dev/StaffModerationPlusX.git
)

echo Adding all changes...
git add -A

echo Committing...
set "DATE=%DATE% %TIME%"
git commit -m "Update %DATE%"

echo Pushing to GitHub...
git push -u origin main

echo Done!
pause
