# syntax=docker/dockerfile:1

# Etape 1 : compilation de l'application Angular avec Node.
FROM node:24-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# Etape 2 : service des fichiers statiques par nginx (proxy /api -> backend:8080).
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/gestion-stages-frontend/browser /usr/share/nginx/html

EXPOSE 80
