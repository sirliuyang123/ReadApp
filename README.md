# ReadPaw Converter

ReadPaw Converter is a Vue 3 + Spring Boot document conversion prototype. It imports `.doc`, `.docx`, and `.txt` files, previews parsed text in a reader layout, and exports reader-friendly `EPUB`, `TXT`, or `HTML` files.

## Project Structure

```text
.
+-- src/        # Vue frontend
+-- backend/    # Spring Boot document parsing and conversion API
+-- index.html
+-- package.json
`-- vite.config.js
```

## Frontend

```bash
npm install
npm run dev
npm run build
```

The Vite dev server runs at `http://127.0.0.1:8080` and proxies `/api` requests to the backend at `http://127.0.0.1:8090`.
On Windows, `start-dev-8080.cmd` starts the same frontend dev server.

## Backend

Requirements: JDK 17+ and Maven 3.9+.

```bash
cd backend
mvn spring-boot:run
mvn test
```

## Git Baseline

Generated files and local-only assets are ignored by `.gitignore`, including `node_modules/`, `dist/`, `.npm-cache/`, `Book/`, logs, and backend build output.
