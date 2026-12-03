// Dev server proxy: /api goes to the Spring Boot backend.
// Default http://localhost:8081; override with API_URL, e.g. API_URL=http://localhost:8081 npm start
export default {
  '/api': {
    target: process.env.API_URL || 'http://localhost:8081',
    secure: false,
    changeOrigin: true,
  },
};
