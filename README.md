# YESMIN AI - Phase 1

## GitHub par upload karna (Termux se)
    pkg update && pkg install git
    cd ~/YesminAI
    git init
    git add .
    git commit -m "Phase 1: project skeleton"
    git branch -M main
    git remote add origin https://github.com/YOUR_USERNAME/YesminAI.git
    git push -u origin main

GitHub password ki jagah Personal Access Token use karein.

## APK kaise milega
1. GitHub repo ke Actions tab mein jayein.
2. "Build APK" run green hone ka wait karein (3-6 min).
3. Artifacts se "yesmin-debug-apk" download karein, unzip karke APK install karein.

## Phase 1 test
- App dark navy screen par khulna chahiye.
- "YESMIN AI" aur status line dikhni chahiye.
