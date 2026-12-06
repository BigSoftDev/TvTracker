# TvTracker

TvTracker is a web application for browsing TV shows and tracking episodes for
multiple users. Users can browse the show catalog, follow shows in My Shows,
manage show preferences, view episodes by season, and mark episodes or entire
seasons as watched. The home page summarizes aired, unwatched episodes by show.
The backend can also import show and episode data from TheTVDB API.

## Technology stack

- **Frontend:** Angular 18, TypeScript, RxJS, Angular Router, Angular Material
- **Backend:** Java 17, Spring Boot 4, Spring MVC, Spring Data JPA
- **Database:** PostgreSQL
- **External data:** TheTVDB API v4
- **Build tools:** Angular CLI/npm and Maven Wrapper

## Application structure

```text
TvTracker/
├── tvtracker-frontend/
│   └── src/app/
│       ├── components/   # Home, show browsing/details, episode and user UI
│       ├── guards/       # Route guards
│       ├── models/       # Frontend TypeScript models
│       └── service/      # HTTP clients for backend APIs
├── tvtracker-backend/
│   └── src/main/java/com/rrdz/tvtracker/
│       ├── config/       # Application configuration
│       ├── controller/   # REST API endpoints
│       ├── dto/          # API response/request objects
│       ├── entity/       # JPA entities
│       ├── model/        # Shared backend enums and domain types
│       ├── repository/   # Spring Data persistence and queries
│       └── service/      # Business logic and TheTVDB integration
├── docker-compose.yml    # Local PostgreSQL, backend, and frontend services
└── reset_database.sql    # Destructive development database reset script
```

### Main application flows

- The Angular app calls the Spring REST API on `http://localhost:8080`.
- User, show, episode, and watched-episode data are persisted in PostgreSQL.
- Users can search and page through the show catalog, then add shows to their
  personal list.
- Episode details are loaded for a show and combined with the selected user's
  watched state.
- The home page retrieves unwatched episodes for a user, grouped by show. Only
  non-zero-season episodes with an air date on or before today are included.
- The backend uses TheTVDB API v4 to import show and episode information.

## Prerequisites

- Java 17 or newer
- Node.js and npm (use the versions supported by Angular 18)
- Docker with Docker Compose, or a separately running PostgreSQL server
- A TheTVDB API key for TVDB import operations

## Build and run locally

Run commands from the repository root unless a directory change is shown.

### 1. Start PostgreSQL

The included Compose file configures PostgreSQL for local development:

```powershell
docker compose up -d db
```

The backend defaults to a PostgreSQL database at `localhost:5432` with database
name `tvtracker`. The local Compose configuration supplies matching development
database settings. If using another PostgreSQL instance, configure the
`spring.datasource.*` properties accordingly.

Flyway applies versioned schema migrations from
`tvtracker-backend/src/main/resources/db/migration` when the backend starts.
Hibernate schema validation (`ddl-auto=validate`) then checks that the database
matches the JPA entities. The development-only `reset_database.sql` script
drops the public schema and all its data; after running it, restart the backend
so Flyway can recreate the schema. Use it only when intentionally resetting a
development database. A non-empty schema without Flyway history is baselined at
version 1, then Flyway applies later migrations to bring it forward without
discarding rows. Unknown or incompatible schemas may still need a deliberate
upgrade plan.

### 2. Configure TheTVDB access

Set the `TVDB_API_KEY` environment variable in the shell that will run the
backend. Keep the key private and do not commit it to source control.

```powershell
$env:TVDB_API_KEY = "your-tvdb-api-key"
```

### 3. Build and run the backend

```powershell
Set-Location tvtracker-backend
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

The REST API runs at `http://localhost:8080`. To run backend tests:

```powershell
.\mvnw.cmd test
```

Some integration tests may require the configured PostgreSQL database to be
running.

### Run the backend in Docker

The full-stack command below builds and starts the backend alongside Postgres
and Angular. The backend is reachable by other Compose services at
`http://backend:8080`; its port is not published to the host. Compose waits for
PostgreSQL to be healthy before starting the backend. Set `TVDB_API_KEY` in
the shell before starting Compose to use TVDB import features; the backend can
start without it.

The Docker image builds the backend with the Maven Wrapper and runs it on Java
17. For local development without Docker, the regular Maven commands above
remain available.

### Run the Angular dev server in Docker

From a fresh clone, run this from the repository root to build and start all
three services:

```powershell
docker compose up --build
```

Open `http://localhost:4200`. The frontend runs Angular's dev server in a
container, bind-mounts the frontend source for live reload, and proxies `/api`
to the backend service. Compose waits for Postgres and the backend health checks
before starting dependent services. Postgres is pinned to version 18.6 and
stores its data in the `tvtracker-data` named volume. Flyway creates the schema
on the first backend startup; no seed data is included.

The Compose defaults and `.env.example` are for local development only. You
can optionally copy `.env.example` to `.env` to override the database
credentials, published database/frontend ports, or TVDB API key. Keep `.env`
private; it is ignored by Git. The app can start without a TVDB key, but TVDB
import features need one. The host ports bind to loopback and this Angular
dev-server setup is not intended to be exposed directly to the internet.

Stop the services with `docker compose down`; the named database volume is
preserved. `docker compose down -v` deletes the database volume. The
development-only `reset_database.sql` also deletes database contents.

The backend also synchronizes episodes for shows followed by any user once per
day at 3:00 AM in the server's local time zone. It fetches all TVDB pages,
inserts episodes that are not in the database, and fills blank episode details
without overwriting saved values. Shows without a TVDB ID are skipped and
logged.

### 4. Build and run the frontend

In a separate terminal:

```powershell
Set-Location tvtracker-frontend
npm install
npm start
```

Open `http://localhost:4200` on the laptop. The `npm start` script binds the
Angular development server to the laptop's network interfaces and proxies
`/api` requests to the backend. To access it from a phone on the same private
Wi-Fi, open `http://<laptop-private-IP>:4200` on the phone and allow inbound
TCP port `4200` in Windows Defender Firewall for the Private profile and local
subnet only. The backend and database do not need to be exposed to the LAN.

To add the restricted firewall rule, run this in an elevated PowerShell window:

```powershell
New-NetFirewallRule -DisplayName "TvTracker Angular Dev Server (Private LAN)" `
  -Direction Inbound -Action Allow -Protocol TCP -LocalPort 4200 `
  -Profile Private -RemoteAddress LocalSubnet
```

Remove this rule when LAN access is no longer needed:

```powershell
Remove-NetFirewallRule -DisplayName "TvTracker Angular Dev Server (Private LAN)"
```

To create a production build:

```powershell
npm run build
```

The generated frontend files are written to `tvtracker-frontend/dist/`.

## API overview

The backend base URL is `http://localhost:8080` when run directly on the host;
inside Compose, other services reach it at `http://backend:8080`.

| Area | Endpoint | Purpose |
|---|---|---|
| User management | `/api/auth` | List users, create/select a user, and delete users |
| Shows | `/api/shows/allShows` | List the show catalog |
| Shows | `/api/shows/allShowsByUser/{userId}` | Search and page through shows with the user's show state |
| Episodes | `/api/episodes/show/{showId}?userId={userId}` | Load show episodes with watched state |
| Episodes | `/api/episodes/unwatched?userId={userId}` | Get eligible unwatched episodes grouped by show |
| User shows | `/api/user-shows` | Follow, unfollow, and update a user's shows |
| TVDB import | `/api/util/top-shows`, `/api/util/all-shows` | Import show data from TheTVDB |

Show catalog pagination uses Spring Data's zero-based `page` and `size`
parameters. The user-specific show search also accepts `englishOnly` (defaults
to `true`) and `sortBy` (`name` or `score`, defaults to `score`). English-only
search includes names beginning with an ASCII letter or digit. Name sorting is
ascending; score sorting is descending, with unscored shows last. For example:

```text
GET /api/shows/allShowsByUser/1?search=office&page=0&size=20&englishOnly=true&sortBy=score
```

## Development notes

- Frontend tests run with `npm test`.
- Backend test and build commands use the checked-in Maven Wrapper
  (`mvnw.cmd` on Windows).
- TVDB import endpoints require a valid API key and network access to TheTVDB.
