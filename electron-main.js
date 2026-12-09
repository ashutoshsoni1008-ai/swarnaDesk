const { app, BrowserWindow, dialog, shell } = require('electron');
const path = require('path');
const fs = require('fs');

app.commandLine.appendSwitch('disable-features', 'CalculateNativeWinOcclusion');

function copyFolderSync(from, to) {
  if (!fs.existsSync(from)) return;
  fs.mkdirSync(to, { recursive: true });
  for (const item of fs.readdirSync(from)) {
    const src = path.join(from, item);
    const dest = path.join(to, item);
    if (fs.lstatSync(src).isDirectory()) {
      copyFolderSync(src, dest);
    } else {
      fs.copyFileSync(src, dest);
    }
  }
}

async function checkMonthlyBackup(win) {
  const userDataPath = app.getPath('userData');
  const trackerFile = path.join(userDataPath, 'backup-tracker.json');
  const now = new Date();
  let shouldRemind = false;

  if (!fs.existsSync(trackerFile)) {
    shouldRemind = true;
  } else {
    try {
      const saved = JSON.parse(fs.readFileSync(trackerFile, 'utf8'));
      const lastDate = new Date(saved.lastBackup);
      const nextDueDate = new Date(lastDate);
      nextDueDate.setMonth(nextDueDate.getMonth() + 1);
      if (now >= nextDueDate) {
        shouldRemind = true;
      }
    } catch (e) {
      shouldRemind = true;
    }
  }

  if (!shouldRemind) return;

  const choice = await dialog.showMessageBox(win, {
    type: 'info',
    title: 'SwarnaDesk Monthly Backup Alert',
    message: 'Monthly Backup Reminder (Ashutosh Jewellers)',
    detail: '1 mahina poora ho gaya hai! Apne bills, girvi aur rate data ko safe rakhne ke liye abhi D: Drive ya External SSD mein backup save kar lein.',
    buttons: ['Abhi Backup Save Karein', 'Baad Mein Yaad Dilayein'],
    defaultId: 0
  });

  if (choice.response === 0) {
    const folderPick = await dialog.showOpenDialog(win, {
      title: 'Backup Save Karne Ke Liye Folder Chunein (D: Drive ya SSD)',
      properties: ['openDirectory']
    });

    if (!folderPick.canceled && folderPick.filePaths.length > 0) {
      const dateTag = now.toISOString().split('T')[0];
      const backupDest = path.join(folderPick.filePaths[0], `SwarnaDesk-Backup-${dateTag}`);
      fs.mkdirSync(backupDest, { recursive: true });

      copyFolderSync(path.join(userDataPath, 'Local Storage'), path.join(backupDest, 'Local Storage'));
      copyFolderSync(path.join(userDataPath, 'IndexedDB'), path.join(backupDest, 'IndexedDB'));

      fs.writeFileSync(trackerFile, JSON.stringify({ lastBackup: now.toISOString() }));

      await dialog.showMessageBox(win, {
        type: 'info',
        title: 'Backup Complete!',
        message: 'Aapka data safaltapoorvak save ho gaya hai!',
        detail: `Location: ${backupDest}\nAgla alert agle mahine isi tarikh ko aayega.`
      });
      shell.openPath(backupDest);
    }
  }

  win.focus();
  win.webContents.focus();
}

function createWindow() {
  const win = new BrowserWindow({
    width: 1280,
    height: 820,
    title: 'SwarnaDesk - Ashutosh Jewellers',
    icon: path.join(__dirname, 'web', 'icon-512.png'),
    autoHideMenuBar: true,
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      backgroundThrottling: false
    }
  });

  win.maximize();
  win.loadFile(path.join(__dirname, 'web', 'index.html'));

  win.once('ready-to-show', () => {
    win.show();
    win.focus();
    win.webContents.focus();
    setTimeout(() => checkMonthlyBackup(win), 1500);
  });

  win.webContents.on('did-finish-load', () => {
    win.webContents.executeJavaScript(`
      document.addEventListener('mousedown', (e) => {
        if (e.target && (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA' || e.target.tagName === 'SELECT')) {
          window.focus();
          setTimeout(() => e.target.focus(), 10);
        }
      }, true);
    `);
  });

  win.on('focus', () => {
    win.webContents.focus();
  });
}

app.whenReady().then(createWindow);

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
