# ===== build stage =====
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# ===== runtime stage =====
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Angular 20 -> dist/<project-name>/browser (souvent), sinon dist/<project-name>
# On copie tout le dist d'un coup, puis on déplace si besoin
COPY --from=build /app/dist /usr/share/nginx/html/dist

# Petite astuce: servir directement le "premier" sous-dossier
# (fonctionne si dist ne contient qu'un projet)
RUN set -eux; \
    first="$(ls -1 /usr/share/nginx/html/dist | head -n 1)"; \
    if [ -d "/usr/share/nginx/html/dist/$first/browser" ]; then \
      cp -r "/usr/share/nginx/html/dist/$first/browser/." /usr/share/nginx/html/; \
    else \
      cp -r "/usr/share/nginx/html/dist/$first/." /usr/share/nginx/html/; \
    fi; \
    rm -rf /usr/share/nginx/html/dist

EXPOSE 80