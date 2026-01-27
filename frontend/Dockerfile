# ================================
# Stage 1: Build
# ================================
FROM node:20-alpine AS builder

# Establecer directorio de trabajo
WORKDIR /app

# Copiar archivos de dependencias
COPY package*.json ./

# Instalar TODAS las dependencias (incluyendo devDependencies para el build)
RUN npm install && \
    npm cache clean --force

# Copiar código fuente
COPY . .

# Variables de entorno para el build
ARG VITE_API_BASE_URL
ARG VITE_WS_URL
ARG VITE_APP_TITLE
ARG VITE_MAX_FILE_SIZE
ARG VITE_KEYCLOAK_URL
ARG VITE_KEYCLOAK_REALM
ARG VITE_KEYCLOAK_CLIENT_ID

ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
ENV VITE_WS_URL=${VITE_WS_URL}
ENV VITE_APP_TITLE=${VITE_APP_TITLE}
ENV VITE_MAX_FILE_SIZE=${VITE_MAX_FILE_SIZE}
ENV VITE_KEYCLOAK_URL=${VITE_KEYCLOAK_URL}
ENV VITE_KEYCLOAK_REALM=${VITE_KEYCLOAK_REALM}
ENV VITE_KEYCLOAK_CLIENT_ID=${VITE_KEYCLOAK_CLIENT_ID}

# Build de producción con Vite (sin type-check para Docker)
RUN npm run build-only

# ================================
# Stage 2: Runtime (Nginx)
# ================================
FROM nginx:1.25-alpine AS production

# Metadatos de la imagen
LABEL maintainer="your-email@example.com"
LABEL description="Frontend Vue 3 + Vuetify con Vite y Nginx"
LABEL version="1.0"

# Instalar herramientas útiles para debugging (opcional)
RUN apk add --no-cache curl

# Copiar archivos compilados desde el stage de build
COPY --from=builder /app/dist /usr/share/nginx/html

# Copiar configuración personalizada de Nginx
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Crear directorio para logs
RUN mkdir -p /var/log/nginx && \
    chown -R nginx:nginx /var/log/nginx

# Exponer puerto 80
EXPOSE 80

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD curl -f http://localhost/ || exit 1

# Iniciar Nginx
CMD ["nginx", "-g", "daemon off;"]
