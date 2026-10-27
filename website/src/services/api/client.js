/**
 * Quizora 2.0 API Client
 * Seamlessly interfaces with PHP Backend at /backend/api/
 */

const RAW_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'https://infinity-test.gt.tc/Quizora/backend/';
export const API_BASE_URL = RAW_BASE_URL.endsWith('/') ? RAW_BASE_URL : `${RAW_BASE_URL}/`;

export class ApiError extends Error {
  constructor(message, errorCode = null, status = 500, data = null) {
    super(message);
    this.name = 'ApiError';
    this.errorCode = errorCode;
    this.status = status;
    this.data = data;
  }
}

/**
 * Helper to get active session token from storage
 */
export function getStoredToken() {
  return localStorage.getItem('quizora_token') || sessionStorage.getItem('quizora_token') || null;
}

export function setStoredToken(token, remember = true) {
  if (token) {
    if (remember) {
      localStorage.setItem('quizora_token', token);
    } else {
      sessionStorage.setItem('quizora_token', token);
    }
  } else {
    localStorage.removeItem('quizora_token');
    sessionStorage.removeItem('quizora_token');
  }
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem('quizora_user') || sessionStorage.getItem('quizora_user');
    return raw ? JSON.parse(raw) : null;
  } catch (e) {
    return null;
  }
}

export function setStoredUser(user, remember = true) {
  if (user) {
    const json = JSON.stringify(user);
    if (remember) {
      localStorage.setItem('quizora_user', json);
    } else {
      sessionStorage.setItem('quizora_user', json);
    }
  } else {
    localStorage.removeItem('quizora_user');
    sessionStorage.removeItem('quizora_user');
  }
}

export function clearSession() {
  localStorage.removeItem('quizora_token');
  localStorage.removeItem('quizora_user');
  sessionStorage.removeItem('quizora_token');
  sessionStorage.removeItem('quizora_user');
}

/**
 * Generate full URL for attachment preview through PHP authorization gateway
 */
export function getAttachmentUrl(filename) {
  if (!filename) return '';
  if (filename.startsWith('http://') || filename.startsWith('https://')) return filename;
  const token = getStoredToken();
  const tokenParam = token ? `&token=${encodeURIComponent(token)}` : '';
  return `${API_BASE_URL}api/complaints/attachment.php?file=${encodeURIComponent(filename)}${tokenParam}`;
}

/**
 * Core HTTP Request Wrapper
 */
export async function apiRequest(endpoint, {
  method = 'GET',
  params = null,
  body = null,
  headers = {},
  isFormData = false,
  requiresAuth = true,
} = {}) {
  // Normalize endpoint: strip leading slash
  const cleanEndpoint = endpoint.startsWith('/') ? endpoint.slice(1) : endpoint;
  let url = `${API_BASE_URL}${cleanEndpoint}`;

  if (params && Object.keys(params).length > 0) {
    const searchParams = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        searchParams.append(key, value);
      }
    });
    const queryString = searchParams.toString();
    if (queryString) {
      url += (url.includes('?') ? '&' : '?') + queryString;
    }
  }

  const finalHeaders = { ...headers };

  if (requiresAuth) {
    const token = getStoredToken();
    if (token) {
      finalHeaders['Authorization'] = `Bearer ${token}`;
    }
  }

  const fetchOptions = {
    method,
    headers: finalHeaders,
  };

  if (body) {
    if (isFormData) {
      fetchOptions.body = body; // Browser sets multipart boundary automatically
    } else {
      finalHeaders['Content-Type'] = 'application/json';
      fetchOptions.body = JSON.stringify(body);
    }
  }

  try {
    const response = await fetch(url, fetchOptions);

    let json;
    const contentType = response.headers.get('content-type');
    if (contentType && contentType.includes('application/json')) {
      json = await response.json();
    } else {
      const text = await response.text();
      try {
        json = JSON.parse(text);
      } catch (err) {
        throw new ApiError(
          `Server returned unexpected response (status ${response.status})`,
          'NON_JSON_RESPONSE',
          response.status,
          text
        );
      }
    }

    // Check application envelope success
    if (!response.ok || json.success === false) {
      // 401 Session expired / unauthorized
      if (response.status === 401 || json.error_code === 'SESSION_EXPIRED' || json.error_code === 'SESSION_REVOKED') {
        window.dispatchEvent(new CustomEvent('quizora:session-expired', { detail: json }));
      }
      throw new ApiError(
        json.message || `Request failed with HTTP status ${response.status}`,
        json.error_code || null,
        response.status,
        json.data || null
      );
    }

    return json.data !== undefined ? json.data : json;
  } catch (error) {
    if (error instanceof ApiError) {
      throw error;
    }
    throw new ApiError(error.message || 'Network connection failed', 'NETWORK_ERROR', 0);
  }
}
