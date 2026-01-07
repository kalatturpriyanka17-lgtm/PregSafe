# Backend Sync Scripts

This folder contains scripts to automatically sync your PHP backend files from the project to XAMPP's htdocs folder.

## 📁 Files Created

1. **sync_backend.bat** - Windows Batch File (Double-click to run)
2. **sync_backend.ps1** - PowerShell Script (More detailed output)

---

## 🚀 How to Use

### Option 1: Using Batch File (Easiest)

1. Double-click `sync_backend.bat`
2. Wait for the sync to complete
3. Press any key to close

**When to use:** Quick sync, no setup required

---

### Option 2: Using PowerShell Script (Recommended)

1. Right-click `sync_backend.ps1`
2. Select "Run with PowerShell"
3. If you get an execution policy error, open PowerShell as Administrator and run:
   ```powershell
   Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
   ```
4. Then try running the script again

**When to use:** Better visual feedback, detailed file listing

---

## 📋 What Gets Synced

✅ All PHP files (*.php)
- config.php
- login.php
- register.php
- add_doctor.php
- update_doctor.php
- forgot_password.php
- reset_password.php
- add_patient.php
- get_all_doctors.php
- get_patient_profile.php
- update_credentials.php
- ... and any other PHP files

✅ PHPMailer folder (if exists)
- PHPMailer/PHPMailer.php
- PHPMailer/SMTP.php
- PHPMailer/Exception.php

---

## 📍 Sync Paths

**From (Project):**
```
c:\Users\Admin\AndroidStudioProjects\MyApplication\php_backend\
```

**To (XAMPP):**
```
C:\xampp\htdocs\php_backend\
```

---

## ⚡ When to Run

Run the sync script whenever you:
- ✏️ Create a new PHP file
- 🔧 Modify existing PHP files
- 🐛 Fix bugs in backend code
- ➕ Add new API endpoints
- 🔄 Update database queries

---

## 🎯 Quick Workflow

1. **Edit PHP files** in your project folder
2. **Run sync script** to copy to XAMPP
3. **Test API** in your Android app or Postman
4. **Repeat** as needed

---

## ✅ Verification

After running the sync script, verify files are copied:

1. Open File Explorer
2. Navigate to: `C:\xampp\htdocs\php_backend\`
3. Check if your PHP files are there
4. Check the timestamp to ensure they're recent

Or test directly:
```
http://192.168.31.130/php_backend/update_doctor.php
```

---

## 🛠️ Troubleshooting

### Problem: "Access Denied" error
**Solution:** Run the script as Administrator

### Problem: Files not copying
**Solution:** 
1. Check if XAMPP is installed at `C:\xampp`
2. Ensure Apache is running in XAMPP Control Panel
3. Manually create the folder: `C:\xampp\htdocs\php_backend\`

### Problem: PowerShell script won't run
**Solution:** Change execution policy (see Option 2 above)

---

## 💡 Pro Tip

**Add to Desktop:** Create a shortcut to `sync_backend.bat` on your desktop for quick access!

1. Right-click `sync_backend.bat`
2. Select "Create shortcut"
3. Drag shortcut to Desktop
4. Rename to "Sync Backend" (optional)

Now you can sync with just one double-click from your desktop! 🚀

---

## 📝 Notes

- The script uses `/Y` flag to overwrite existing files without prompting
- Original project files are never modified
- Only copies FROM project TO XAMPP (one-way sync)
- Safe to run multiple times

---

## 🎉 Happy Coding!

Your backend files will always be in sync with XAMPP! 
No more 404 errors! ✨
