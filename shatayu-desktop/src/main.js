const { app, BrowserWindow, Menu, ipcMain, dialog, shell } = require("electron");
const path = require("path");
const fs = require("fs");
const http = require("http");
const { spawn } = require("child_process");

const DEFAULT_PORT = 54321;
const DEFAULT_DB_URL = "jdbc:mysql://localhost:3306/shatayudbbakup";
const DEFAULT_DB_USER = "root";
const DEFAULT_DB_PASSWORD = "shetty";

let backendProcess = null;
let mainWindow = null;
let settingsWindow = null;

// Config lives in the per-user app data dir, never inside the install
// directory, so reinstalling/upgrading/uninstalling the app can never
// touch it (and it is NOT the database itself - just connection info).
function getConfigDir() {
  return path.join(app.getPath("userData"), "config");
}

function getConfigPath() {
  return path.join(getConfigDir(), "application.properties");
}

function ensureConfig() {
  const configPath = getConfigPath();
  if (fs.existsSync(configPath)) {
    return configPath;
  }
  fs.mkdirSync(getConfigDir(), { recursive: true });
  const defaults = [
    `server.port=${DEFAULT_PORT}`,
    `spring.datasource.url=${DEFAULT_DB_URL}`,
    `spring.datasource.username=${DEFAULT_DB_USER}`,
    `spring.datasource.password=${DEFAULT_DB_PASSWORD}`,
    "",
  ].join("\n");
  fs.writeFileSync(configPath, defaults, "utf8");
  return configPath;
}

function readConfig() {
  const configPath = ensureConfig();
  const text = fs.readFileSync(configPath, "utf8");
  const values = {
    port: DEFAULT_PORT,
    dbUrl: DEFAULT_DB_URL,
    dbUser: DEFAULT_DB_USER,
    dbPassword: DEFAULT_DB_PASSWORD,
  };
  for (const line of text.split("\n")) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith("#")) continue;
    const idx = trimmed.indexOf("=");
    if (idx === -1) continue;
    const key = trimmed.slice(0, idx).trim();
    const value = trimmed.slice(idx + 1).trim();
    if (key === "server.port") values.port = Number(value) || DEFAULT_PORT;
    if (key === "spring.datasource.url") values.dbUrl = value;
    if (key === "spring.datasource.username") values.dbUser = value;
    if (key === "spring.datasource.password") values.dbPassword = value;
  }
  return values;
}

function writeConfig({ port, dbUrl, dbUser, dbPassword }) {
  const configPath = getConfigPath();
  const text = [
    `server.port=${port}`,
    `spring.datasource.url=${dbUrl}`,
    `spring.datasource.username=${dbUser}`,
    `spring.datasource.password=${dbPassword}`,
    "",
  ].join("\n");
  fs.writeFileSync(configPath, text, "utf8");
}

function getJavaBinary() {
  const exeName = process.platform === "win32" ? "java.exe" : "java";
  if (app.isPackaged) {
    return path.join(process.resourcesPath, "jre", "bin", exeName);
  }
  // Dev mode: fall back to a JRE bundled next to this repo if present,
  // otherwise assume `java` is on PATH (a local JDK install).
  const devJre = path.join(__dirname, "..", "resources", process.platform === "win32" ? "jre-win" : "jre-mac", "bin", exeName);
  if (fs.existsSync(devJre)) return devJre;
  return "java";
}

function getJarPath() {
  if (app.isPackaged) {
    return path.join(process.resourcesPath, "app.jar");
  }
  const bundled = path.join(__dirname, "..", "resources", "app.jar");
  if (fs.existsSync(bundled)) return bundled;
  // Dev convenience: run straight out of the backend's Maven build.
  return path.join(__dirname, "..", "..", "shatayu-backend", "target", "clinicmgmt-0.0.1-SNAPSHOT.jar");
}

function startBackend(configPath) {
  const javaBin = getJavaBinary();
  const jarPath = getJarPath();
  const logDir = path.join(app.getPath("userData"), "logs");
  fs.mkdirSync(logDir, { recursive: true });
  const logStream = fs.createWriteStream(path.join(logDir, "backend.log"), { flags: "a" });

  backendProcess = spawn(
    javaBin,
    ["-jar", jarPath, `--spring.config.additional-location=file:${configPath}`],
    { stdio: ["ignore", "pipe", "pipe"] }
  );
  backendProcess.stdout.pipe(logStream);
  backendProcess.stderr.pipe(logStream);
  backendProcess.on("error", (err) => {
    dialog.showErrorBox(
      "Shatayu could not start",
      `Failed to launch the backend process (${javaBin}):\n${err.message}`
    );
  });
  return backendProcess;
}

function waitForBackend(port, timeoutMs = 60000) {
  const deadline = Date.now() + timeoutMs;
  return new Promise((resolve, reject) => {
    const attempt = () => {
      const req = http.get({ host: "localhost", port, path: "/test", timeout: 2000 }, (res) => {
        res.resume();
        resolve();
      });
      req.on("error", () => {
        if (Date.now() > deadline) {
          reject(new Error("Backend did not become ready in time."));
        } else {
          setTimeout(attempt, 1000);
        }
      });
    };
    attempt();
  });
}

function createMainWindow(port) {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 860,
    title: "Shatayu",
    webPreferences: {
      contextIsolation: true,
    },
  });
  mainWindow.loadURL(`http://localhost:${port}`);
  mainWindow.on("closed", () => {
    mainWindow = null;
  });
}

function createSettingsWindow() {
  if (settingsWindow) {
    settingsWindow.focus();
    return;
  }
  settingsWindow = new BrowserWindow({
    width: 480,
    height: 420,
    title: "Shatayu Settings",
    parent: mainWindow || undefined,
    webPreferences: {
      contextIsolation: true,
      preload: path.join(__dirname, "settings-preload.js"),
    },
  });
  settingsWindow.setMenuBarVisibility(false);
  settingsWindow.loadFile(path.join(__dirname, "settings.html"));
  settingsWindow.on("closed", () => {
    settingsWindow = null;
  });
}

ipcMain.handle("settings:get", () => readConfig());

ipcMain.handle("settings:save", (_event, values) => {
  writeConfig(values);
  return { ok: true };
});

ipcMain.handle("settings:restart-backend", async () => {
  if (backendProcess) {
    backendProcess.kill();
  }
  app.relaunch();
  app.exit(0);
});

function buildMenu() {
  const template = [
    {
      label: "Shatayu",
      submenu: [
        { label: "Settings...", click: () => createSettingsWindow() },
        { type: "separator" },
        { label: "Open Logs Folder", click: () => shell.openPath(path.join(app.getPath("userData"), "logs")) },
        { type: "separator" },
        { role: "quit" },
      ],
    },
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

async function boot() {
  const configPath = ensureConfig();
  const { port } = readConfig();

  buildMenu();
  startBackend(configPath);

  try {
    await waitForBackend(port);
    createMainWindow(port);
  } catch (err) {
    dialog.showErrorBox(
      "Shatayu backend did not start",
      `${err.message}\n\nCheck the log at:\n${path.join(app.getPath("userData"), "logs", "backend.log")}`
    );
    app.quit();
  }
}

const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on("second-instance", () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore();
      mainWindow.focus();
    }
  });

  app.whenReady().then(boot);

  app.on("window-all-closed", () => {
    app.quit();
  });

  app.on("before-quit", () => {
    if (backendProcess) {
      backendProcess.kill();
      backendProcess = null;
    }
  });
}
