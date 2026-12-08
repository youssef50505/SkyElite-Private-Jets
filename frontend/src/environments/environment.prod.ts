// Production: the portal and the API are served from the same origin, so the
// browser calls /api/v1 and the web server proxies it to the backend.
export const environment = {
  production: true,
  apiBaseUrl: '/api/v1'
};
