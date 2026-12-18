import { apiRequest } from './client';

export const publicApi = {
  getAppVersion(platform = 'android') {
    return apiRequest('api/app/version.php', {
      params: { platform },
      requiresAuth: false,
    });
  },
  getActiveClasses() {
    return apiRequest('api/classes.php', {
      requiresAuth: false,
    });
  },
  getFaqs(category = '', options = {}) {
    return apiRequest('api/help/faqs.php', {
      params: category ? { category } : {},
      requiresAuth: Boolean(options?.requiresAuth),
    });
  },
};

export default publicApi;
