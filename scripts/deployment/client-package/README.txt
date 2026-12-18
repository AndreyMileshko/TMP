TOP Manufacturing Platform (TMP) — Windows client package
===========================================================

First-time setup on this computer:
  1. Unzip the entire folder to a temporary location (for example Downloads\TMP-Client).
  2. Double-click Install-TMP.cmd.
     Optional: Install-TMP.cmd "D:\Custom\Folder" for a non-default install location.
  3. TMP installs to %LOCALAPPDATA%\Programs\TMP\ (no administrator rights).
  4. Enter the main TMP computer network name or IP address and the database password.
  5. Use the TMP shortcut on the desktop or Start menu.

Everyday use:
  Double-click the TMP shortcut (or Start-TMP.cmd in the install folder).

Upgrade:
  Unzip a newer package and run Install-TMP.cmd again.
  Your server address and saved database password are kept.

Requirements:
  - Windows 10/11 64-bit
  - Network access to PostgreSQL on the main TMP computer (port 55432 by default)
  - TMP application login (not the database password) when the sign-in window opens

This package does not include Docker, PostgreSQL, or the TMP source repository.
Do not copy credentials from another computer.