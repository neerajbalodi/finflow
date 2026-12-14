# Static UI served by nginx. Non-root friendly (listens on 8080, writes only /tmp),
# so it runs cleanly under the chart's runAsUser: 1000 security context.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/nginx.conf
COPY index.html /usr/share/nginx/html/index.html
EXPOSE 8080
