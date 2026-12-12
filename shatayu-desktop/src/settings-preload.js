const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("shatayuSettings", {
  get: () => ipcRenderer.invoke("settings:get"),
  save: (values) => ipcRenderer.invoke("settings:save", values),
  restartBackend: () => ipcRenderer.invoke("settings:restart-backend"),
});
