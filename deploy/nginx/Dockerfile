# nginx de SYGEFE, configuration incluse dans l'image (rien à monter sur le serveur).
# Construit depuis la racine du dépôt :  docker build -f deploy/nginx/Dockerfile -t sygefe-nginx:<version> .
FROM nginx:1.30-alpine
RUN rm -f /etc/nginx/conf.d/default.conf
COPY deploy/nginx/sygefe.conf deploy/nginx/sygefe-proxy.inc /etc/nginx/conf.d/
EXPOSE 80
