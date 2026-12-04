# Run ThingShop2 with Docker

Docker runs the Java backend and PostgreSQL in separate containers. Compose describes how to start and connect them. You need Docker Desktop running in Linux container mode; Java and PostgreSQL do not need to be installed on the host for this setup.

## Start the application

Open PowerShell in the project folder:

```powershell
cd 'C:\Web Dev\tsp'
```

A local `.env` file was created during setup with a generated database password. It is excluded from Git and the Docker build context. For a fresh clone, create your own copy before starting:

```powershell
Copy-Item .env.example .env
```

Replace the placeholder password in `.env`. Do not overwrite an existing `.env` or change its password after initializing the database without also changing the database user's password. A PowerShell `DB_PASSWORD` environment variable takes precedence over the value in `.env`.

Start Docker Desktop and wait until its engine is running, then run:

```powershell
docker compose up --build
```

The first run downloads the Java and PostgreSQL images, builds and tests the Java application, and creates the database. Later builds reuse cached layers where possible. Leave the terminal open to see application and database logs.

Open:

- API: <http://127.0.0.1:5000/products>
- Swagger UI: <http://127.0.0.1:5000/swagger-ui/index.html>

The products endpoint returns an empty list on a fresh database. There is no React frontend in this local project yet.

## Understand the files

| File | What it does |
| --- | --- |
| [Dockerfile](Dockerfile) | Builds and tests the backend using Java 27, then copies the runnable JAR into a separate Java runtime image |
| [compose.yaml](compose.yaml) | Defines the backend and database services, connection settings, port mapping, database initialization, and persistent volume |
| [.dockerignore](.dockerignore) | Keeps local secrets, IDE files, and existing build output out of the Docker build context |
| [.env.example](.env.example) | Shows the required environment variable using a placeholder |
| `.env` | Holds the actual local database password; do not commit this file |

An **image** is the packaged program and its runtime. A **container** is an instance running from an image. The Dockerfile creates the backend image; Compose starts containers from that image and the official PostgreSQL image.

## Follow the Dockerfile

The first stage starts from `eclipse-temurin:27-jdk`, which includes Java's compiler. It copies the Maven wrapper, project configuration, source code, and SQL into `/workspace`. Running `sh ./mvnw ... verify` compiles the code, runs the existing tests with H2, and packages the application. A failing test stops the image build.

The second stage starts from `eclipse-temurin:27-jre`, which supplies the runtime. It copies only the runnable JAR from the build stage. `USER 10001:10001` runs the application without root privileges. `ENTRYPOINT` starts the JAR when its container starts.

`EXPOSE 5000` documents the port used inside the image. It does not publish that port by itself; the Compose `ports` entry does that.

## Follow the Compose configuration

There are two services:

- `db` runs PostgreSQL 18 and creates a database named `thingshop` with a user named `thingshop`.
- `app` runs the backend and connects to `jdbc:postgresql://db:5432/thingshop`.

Inside the app container, `localhost` refers to that app container. The hostname `db` reaches the database service through the Compose network. Compose supplies Spring datasource environment variables to override the local connection in `application.properties`.

The app listens on `0.0.0.0` inside its container so port forwarding can reach it. The mapping `127.0.0.1:5000:5000` exposes host port 5000 only on your own computer. PostgreSQL has no published host port in this setup.

Compose waits for the database health check to pass before starting the backend. See Docker's [startup order documentation](https://docs.docker.com/compose/how-tos/startup-order/).

## Understand schema initialization and stored data

The database container mounts [sql/create-tables.sql](sql/create-tables.sql) into `/docker-entrypoint-initdb.d/`. The official PostgreSQL image runs that script when it initializes an empty database directory. It creates the five tables before normal startup. It does not rerun the script every time you start the containers. See the image's [initialization instructions](https://hub.docker.com/_/postgres).

The backend still uses `ddl-auto=validate`: Hibernate checks the tables rather than creating them. The separate password-length migration is unnecessary for this fresh database because the creation script already uses the current password length.

The named volume `postgres-data` stores PostgreSQL's records outside the container's disposable filesystem. For PostgreSQL 18, it is mounted at `/var/lib/postgresql`. Normal shutdown and container recreation preserve that volume.

This database is separate from PostgreSQL already installed on your computer. Existing local records are not imported automatically. Changes to the creation script or `.env` do not migrate a database that has already been initialized.

## Useful commands

Run these from the project folder:

```powershell
# Validate configuration without printing the interpolated password.
docker compose config --quiet

# Build and start in the background.
docker compose up --build -d

# Check container status.
docker compose ps

# Read recent application logs.
docker compose logs --tail 100 app

# Open a SQL prompt inside the database container.
docker compose exec db psql -U thingshop -d thingshop

# Stop and remove this project's containers, keeping database records.
docker compose down
```

At the SQL prompt, try `SELECT id, title, price FROM products;` and use `\q` to exit.

When running in the foreground, Ctrl+C stops the running services. Use `docker compose down` afterward to remove the stopped containers. Do not add `--volumes` or `-v` if you want to keep the database records: those options remove the database volume.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Cannot connect to Docker or the Docker pipe is missing | Open Docker Desktop and wait for the engine; inspect its startup error if it cannot start |
| Docker requests a WSL update, virtualization change, restart, or agreement | Complete the requested Docker Desktop setup manually, then retry |
| No matching image for Windows containers | Switch Docker Desktop to Linux containers |
| Host port 5000 is already allocated | Stop the separately running backend in your IDE or change only the host port in Compose |
| Compose says `DB_PASSWORD` is missing | Create `.env` from the example and supply a local password |
| Database password authentication fails after changing `.env` | The volume retains its original database password; restore the matching setting or deliberately change the database user's password |
| Tables are missing after editing the initialization script | Initialization scripts only run on an empty data directory; apply a migration to the existing database |
| Image build fails at Maven | Read the Maven error; the Dockerfile runs the tests and requires access to Maven Central |

The existing GitHub Actions workflow builds and tests Java directly. Adding these files does not make CI build Docker images or deploy the application.
