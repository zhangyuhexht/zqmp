FROM node:24-alpine
WORKDIR /app
COPY vendor/yakult-green-tea-qq-music-api-3.3.9.tgz /vendor/yakult-green-tea-qq-music-api-3.3.9.tgz
COPY repo1/package.json /app/package.json
RUN npm install --no-audit --no-fund
ENV NODE_ENV=production
EXPOSE 3200
CMD ["node", "node_modules/@yakult-green-tea/qq-music-api/dist/src/app.js"]