# Personalized News Aggregator

Collects news from many sources and shows each user the stories they are most likely to read.

| Part | Technology |
|---|---|
| Frontend | HTML5, CSS3, JavaScript (served by Spring Boot) |
| Backend | Java 17, Spring Boot (Controller, Service, Repository) |
| Login | Firebase Authentication, checked with the Firebase Admin SDK |
| Database | H2 for development, Oracle Database with the `oracle` profile |
| AI | Google Gemini API |
| Audio | Web Speech API (browser) |

## Features

- Email and Google login
- News from 11 RSS feeds, refreshed every 10 minutes
- Personal feed based on topics, reading history and hidden stories
- Search, categories and trending words
- Save, hide and mark stories as read
- AI explanation in English, Hindi or Marathi
- Listen with Pause, Resume and Stop
- Notice when new stories arrive
- Reading activity, dark mode and mobile layout

## Folder structure

```
backend/
  src/main/java/com/falguni/news/
    web/        Controllers (REST APIs)
    service/    Business logic, news collector, AI
    repo/       Database access (Spring Data JPA)
    model/      Database tables (entities)
    core/       Recommendation, RSS reading, trending words
    config/     Security and Firebase login check
  src/main/resources/
    static/     Web pages: index.html, css/style.css, js/*.js
    application.properties
```

## Run it

1. Copy `static/js/firebase-config.example.js` to `firebase-config.js` and paste your Firebase web app values.
2. In Eclipse, import `backend` as an existing Maven project.
3. In **Run Configurations > Environment**, add:

| Name | Value |
|---|---|
| `GOOGLE_APPLICATION_CREDENTIALS` | Path to your Firebase private key, for example `C:\keys\news-firebase.json` |
| `GEMINI_API_KEY` | Your Google AI Studio key (optional) |

4. Run `NewsApplication` and open http://localhost:8080

## Oracle Database

Create a user as `SYSTEM`:

```sql
CREATE USER newsapp IDENTIFIED BY "choose_a_password" QUOTA UNLIMITED ON users;
GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE TO newsapp;
```

Then add `SPRING_PROFILES_ACTIVE=oracle` and `DB_PASSWORD` in Run Configurations. Add `DB_URL` too if your service is not `FREEPDB1`.

## API

| Method and path | Use |
|---|---|
| `GET /api/me` | Current user and topics |
| `PUT /api/me/interests` | Save topics |
| `GET /api/news/feed` | Personal feed |
| `GET /api/news?category=&q=` | Category and search |
| `GET /api/news/saved`, `/trending`, `/stats`, `/latest-id` | Other page data |
| `PUT` or `DELETE /api/news/{id}/actions/{READ, SAVE or HIDE}` | Add or remove an action |
| `POST /api/news/{id}/explain?language=Hindi` | AI explanation |

The app stores only the headline, short description and link. The full story opens on the publisher's website.
