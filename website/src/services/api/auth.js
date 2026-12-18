import { apiRequest, setStoredToken, setStoredUser, clearSession } from './client';

export const authApi = {
  async login(email, password, remember = true) {
    const data = await apiRequest('api/auth/login.php', {
      method: 'POST',
      body: { email, password },
      requiresAuth: false,
    });
    if (data?.token && data?.user) {
      setStoredToken(data.token, remember);
      setStoredUser(data.user, remember);
    }
    return data;
  },

  async pinLogin(email, pin, remember = true) {
    const data = await apiRequest('api/auth/pin_verify.php', {
      method: 'POST',
      body: { email, pin },
      requiresAuth: false,
    });
    if (data?.token && data?.user) {
      setStoredToken(data.token, remember);
      setStoredUser(data.user, remember);
    }
    return data;
  },

  async verifyPin(pin) {
    return apiRequest('api/auth/pin_verify.php', {
      method: 'POST',
      body: { pin },
      requiresAuth: true,
    });
  },

  async verifySession(options = {}) {
    try {
      const data = await apiRequest('api/auth/verify_session.php', {
        method: 'GET',
        requiresAuth: true,
        suppressSessionExpired: Boolean(options?.suppressSessionExpired),
      });
      if (data?.user) {
        setStoredUser(data.user);
      }
      return data;
    } catch (err) {
      clearSession();
      throw err;
    }
  },

  async logout() {
    try {
      await apiRequest('api/auth/logout.php', {
        method: 'POST',
        requiresAuth: true,
      });
    } catch (err) {
      // Clear local session even if backend call fails
    } finally {
      clearSession();
    }
  },

  async register(studentData) {
    return apiRequest('api/auth/register.php', {
      method: 'POST',
      body: studentData,
      requiresAuth: false,
    });
  },

  async verifyOtp(email, otp) {
    return apiRequest('api/auth/verify_otp.php', {
      method: 'POST',
      body: { email, otp },
      requiresAuth: false,
    });
  },

  async resendOtp(email) {
    return apiRequest('api/auth/resend_otp.php', {
      method: 'POST',
      body: { email },
      requiresAuth: false,
    });
  },

  async forgotPassword(email) {
    return apiRequest('api/auth/forgot_password.php', {
      method: 'POST',
      body: { email },
      requiresAuth: false,
    });
  },

  async resetPassword({ email, otp, new_password, confirm_password }) {
    return apiRequest('api/auth/reset_password.php', {
      method: 'POST',
      body: { email, otp, token: otp, new_password, confirm_password },
      requiresAuth: false,
    });
  },

  async changePassword({ current_password, new_password, confirm_password }) {
    return apiRequest('api/auth/change_password.php', {
      method: 'POST',
      body: { current_password, new_password, confirm_password },
      requiresAuth: true,
    });
  },

  async setPin(pin, confirm_pin) {
    return apiRequest('api/auth/pin_set.php', {
      method: 'POST',
      body: { pin, confirm_pin },
      requiresAuth: true,
    });
  },

  async changePin(current_pin, new_pin, confirm_pin) {
    return apiRequest('api/auth/pin_change.php', {
      method: 'POST',
      body: { current_pin, new_pin, confirm_pin },
      requiresAuth: true,
    });
  },

  async forgotPin(email) {
    return apiRequest('api/auth/pin_forgot.php', {
      method: 'POST',
      body: { email },
      requiresAuth: false,
    });
  },

  async resetPin({ email, otp, new_pin, confirm_pin }) {
    return apiRequest('api/auth/pin_reset.php', {
      method: 'POST',
      body: { email, otp, token: otp, new_pin, confirm_pin },
      requiresAuth: false,
    });
  },
};

export const authAPI = authApi;
export default authApi;
