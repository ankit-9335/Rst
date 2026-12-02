# ==============================================================================
# Dalchini Frontend — Multi-stage Production Dockerfile
# ==============================================================================
FROM node:20-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json* ./
RUN npm ci

COPY . .
ARG VITE_API_BASE_URL=/api
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
ARG VITE_ALLOW_MOCK_PAYMENTS=false
ENV VITE_ALLOW_MOCK_PAYMENTS=${VITE_ALLOW_MOCK_PAYMENTS}
RUN npm run build

# ==============================================================================
# Runtime Stage (Nginx)
# ==============================================================================
FROM nginx:1.27-alpine AS runtime

# Remove default nginx config and copy custom reverse proxy config
RUN rm -f /etc/nginx/conf.d/default.conf

COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1:80/ >/dev/null || exit 1

CMD ["nginx", "-g", "daemon off;"]
