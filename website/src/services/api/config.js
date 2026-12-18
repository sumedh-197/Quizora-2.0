/**
 * Quizora — Centralized API & Release Configuration
 *
 * Configures the live connection to the production PHP REST API and MySQL database,
 * along with centralized software version and Android distribution metadata.
 */

// Fallback production base URL if VITE_API_BASE_URL is not set
const DEFAULT_RENDER_BASE_URL = 'https://quizora-api-9ncl.onrender.com/';

// Read from Vite environment variable with safe fallback
const envBaseUrl = import.meta.env.VITE_API_BASE_URL;
const rawBaseUrl = (envBaseUrl && typeof envBaseUrl === 'string' && envBaseUrl.trim() !== '')
  ? envBaseUrl.trim()
  : DEFAULT_RENDER_BASE_URL;

// Ensure base URL always ends with exactly one trailing slash
export const API_BASE_URL = rawBaseUrl.endsWith('/') ? rawBaseUrl : `${rawBaseUrl}/`;

export const APP_CONFIG = {
  appName: 'Quizora',
  version: '2.0.0',
  releaseLabel: '2.0',
  androidCompatibility: 'Android 8.0+',
  androidPackageName: 'com.quizora.app',
  apkDownloadPath: '/downloads/Quizora_v2.0.apk',
  apkFilename: 'Quizora_v2.0.apk',
  apiBaseUrl: API_BASE_URL,
  isProduction: import.meta.env.PROD,
  mode: import.meta.env.MODE,
};

/**
 * Resolves an API endpoint path against the centralized API_BASE_URL.
 * Strips leading slashes and prevents duplicate 'backend/' segments.
 */
export function resolveEndpoint(endpoint = '') {
  let clean = String(endpoint).trim();
  if (clean.startsWith('/')) {
    clean = clean.slice(1);
  }
  if (clean.startsWith('backend/')) {
    clean = clean.slice('backend/'.length);
  }
  return `${API_BASE_URL}${clean}`;
}

export default {
  API_BASE_URL,
  APP_CONFIG,
  resolveEndpoint,
};
