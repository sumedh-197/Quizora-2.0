/**
 * Quizora 2.0 — Centralized API & Backend Configuration
 *
 * Configures the live connection to the production PHP REST API and MySQL database
 * hosted on InfinityFree.
 *
 * Source of Truth: https://infinity-test.gt.tc/Quizora/backend/
 */

// Fallback production base URL if VITE_API_BASE_URL is not set
const DEFAULT_INFINITYFREE_BASE_URL = 'https://infinity-test.gt.tc/Quizora/backend/';

// Read from Vite environment variable with safe fallback
const envBaseUrl = import.meta.env.VITE_API_BASE_URL;
const rawBaseUrl = (envBaseUrl && typeof envBaseUrl === 'string' && envBaseUrl.trim() !== '')
  ? envBaseUrl.trim()
  : DEFAULT_INFINITYFREE_BASE_URL;

// Ensure base URL always ends with exactly one trailing slash
export const API_BASE_URL = rawBaseUrl.endsWith('/') ? rawBaseUrl : `${rawBaseUrl}/`;

export const APP_CONFIG = {
  appName: 'Quizora',
  version: '2.0.0',
  apiBaseUrl: API_BASE_URL,
  isProduction: import.meta.env.PROD,
  mode: import.meta.env.MODE,
};

/**
 * Resolves an API endpoint path against the centralized API_BASE_URL.
 * Strips leading slashes and prevents duplicate 'backend/' or 'api/' segments.
 */
export function resolveEndpoint(endpoint = '') {
  let clean = String(endpoint).trim();
  // Strip leading slash
  if (clean.startsWith('/')) {
    clean = clean.slice(1);
  }
  // If the endpoint already starts with 'backend/', strip it since API_BASE_URL includes it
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
