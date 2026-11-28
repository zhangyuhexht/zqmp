FROM node:24-alpine
WORKDIR /app
COPY bff/server.mjs /app/server.mjs
ENV NODE_ENV=production
EXPOSE 3201
CMD ["node", "server.mjs"]