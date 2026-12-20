# Yummy POS on the shop PC

## Every day

- Yummy POS starts by itself when you log in to Windows. Open it with the **Yummy POS** icon on the desktop, or go to `http://localhost:8090`.
- A backup is made every day at 4:30 AM. If the PC is off then, it is made when the PC is next used.

## Backup on a USB drive

The backups in `C:\YummyPOS\backups` do not help if the PC breaks, so also keep a copy on a USB drive:

1. Connect the USB drive.
2. Create a folder called `YummyPOS-Backup` on it. Do not put it inside another folder.
3. Leave the drive connected. Each backup is now copied to it.

To make a backup at once, open `C:\YummyPOS` and run **Back up now**. Backups older than 30 days are removed.

## Restore a backup

1. Open `C:\YummyPOS` and run **Restore a backup**.
2. Type the number of the backup, then type `RESTORE`.

Everything entered after that backup is removed. The current data is backed up first, so you can go back.

If the backup is on a USB drive, copy the file to `C:\YummyPOS\backups` first.

## Receipt printer

1. Install the printer's Windows driver and set the paper size to 80 mm (or 58 mm; also change it in Settings in Yummy POS).
2. Make it the default printer: Windows Settings > Bluetooth & devices > Printers & scanners.
3. Print a test bill. In the print window, switch off "Headers and footers" and set Scale to "Default". The browser remembers this.

## Install or update (developer)

Needs MySQL 8, Java 17 and Node.js, with `yummy_pos` and `yummy_pos_bk` beside each other. In `yummy_pos_bk` run:

```powershell
powershell -ExecutionPolicy Bypass -File deploy\install.ps1
```

Run the same command to update. It makes a backup first, and keeps the data and settings. Log in to Windows with the account that will use the app, because the automatic start and the folder belong to that account.

To practise without touching the real data:

```powershell
powershell -ExecutionPolicy Bypass -File deploy\install.ps1 -InstallDir C:\YummyPOS-practice -Database yummy_pos_practice -Port 8091 -AdminPassword practice-1 -Practice
```

On a new PC: install with `-AdminPassword`, copy a backup to `C:\YummyPOS\backups`, and restore it.

If the app does not start, look in `C:\YummyPOS\logs`.
