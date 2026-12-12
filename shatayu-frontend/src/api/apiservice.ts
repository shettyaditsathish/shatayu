/// <reference types="vite/client" />
// Adjust the path based on where you generated the file

import { Api } from "./api";

// In production the frontend is served by the Spring Boot backend itself
// (same origin), so we target wherever the page is actually being served
// from. In dev, Vite (5173) is separate from the backend, so point
// explicitly at its port.
// NOTE: this must never be "" - the generated Api class does
// `baseURL: axiosConfig.baseURL || "http://localhost:8080"`, and an empty
// string is falsy in JS, so "" silently falls back to that hardcoded
// default instead of resolving relatively.
export const API_BASE_URL = import.meta.env.DEV ? "http://localhost:54321" : window.location.origin;

// Instantiate your generated API class
const apiService = new Api({ baseURL: API_BASE_URL });

export default apiService;
