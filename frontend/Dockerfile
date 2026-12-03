FROM node:24-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi
COPY . .
RUN npm run build -- --configuration production --output-path=/tmp/carhms-dist && \
    if [ -d /tmp/carhms-dist/browser ]; then cp -r /tmp/carhms-dist/browser /tmp/site; else cp -r /tmp/carhms-dist /tmp/site; fi && \
    test -f /tmp/site/index.html

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /tmp/site/ /usr/share/nginx/html/
EXPOSE 80
