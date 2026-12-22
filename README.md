<p align="center">
  <img src="https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 25">
  <img src="https://img.shields.io/badge/Spring_Boot-4.2.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot 4.2.1">
  <img src="https://img.shields.io/badge/Spring_AI-2.1.1-6DB33F?style=for-the-badge&logo=spring&logoColor=white" alt="Spring AI 2.1.1">
  <img src="https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL 16">
  <img src="https://img.shields.io/badge/MIT-License-green?style=for-the-badge" alt="MIT License">
</p>

# Idiomago Backend

Open-source backend for **Idiomago** — a contextual language-learning platform built with **Spring Boot 4.2.1**, **Java 25**, **Spring AI 2.1.1**, and **PostgreSQL 16**.

## Features

| Feature | Description |
|---------|-------------|
| **Contextual Learning Catalog** | Curated real-life situations (Home, Travel, Dining, Work, Casual, Emotions) with Phrasal Verbs, Idioms, Vocabulary & False Friends (`GET`/`POST`/`PATCH`) |
| **Vault & Spaced Repetition (SRS)** | Personal learning vault, collections, due queue, and SM-2 spaced repetition engine |
| **AI Translator & Contextual Refine** | Base translation fallback (`gpt-6-luna`) + contextual idiom refinement (`gpt-5.4-mini`) via Spring AI |
| **Authentication** | JWT + email verification + OAuth2 (Google, GitHub) with Web & Android Capacitor deep-link support |
| **PostgreSQL + Flyway** | Versioned schema migrations (`V1`–`V9`) + idempotent open-source seed command |

## Quick Start (Open Source — 1 Command Seed)

### Prerequisites
- **JDK 25**
- **Docker** (for PostgreSQL)

### 1. Clone & configure environment

```bash
git clone https://github.com/edwin-dev31/idiomago-backend.git
cd idiomago-backend
cp .env.example .env
```

### 2. Start PostgreSQL

```bash
docker compose up -d
```

### 3. Initialize schema & run full database seed (1 command)

Runs all Flyway migrations (`V1`–`V9`: tables, views, 6 situations, ~91 curated phrasal verbs/idioms/vocabulary/false friends) **plus** seeds 12 languages, 10 categories, a verified demo account, starter Vault SRS items, review logs, reactions (`👍`, `❤️`, `🔥`, `💯`), and favorites:

```bash
# macOS / Linux
./mvnw spring-boot:run -Dspring-boot.run.arguments="--app.seed.only=true"

# Windows PowerShell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--app.seed.only=true"
```

> **Demo account created by the seeder:** `demo@idiomago.local` / `Demo1234!`
> The seeder is **100% idempotent** — running it multiple times never duplicates records.

### 4. Start the API

```bash
./mvnw spring-boot:run
```

Server starts at **`http://localhost:1731/idiomago`** (Health check: `GET /idiomago/health`).

## Running Tests

```bash
./mvnw test
```

## Frontend

This backend powers [**Idiomago Frontend**](https://github.com/edwin-dev31/idiomago-frontend) (React + Vite + Capacitor Android APK).

## License

Distributed under the **MIT License**. See [LICENSE](./LICENSE) for more information.
