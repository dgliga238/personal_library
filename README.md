# Personal Library System (PLS)

A web application for managing your personal book collection: the books you own, the books you lend and borrow, and what you are reading. You can also discover other users' libraries and see which of their books are available to borrow.

Built with **Java 21, Spring Boot 3.5 and PostgreSQL** as a layered monolith (REST API + a plain HTML/CSS/JavaScript frontend), and designed to demonstrate **10 GoF design patterns**.

![My library](docs/screenshots/library.png)

---

## Features

- **Accounts:** register, log in (username or email), edit your display name and bio.
- **My library:** add, edit and delete your books; search by title or author, filter by genre or "lendable only", sort. Book covers are loaded automatically from [Open Library](https://openlibrary.org) when a book has an ISBN.
- **Loans:**
  - lend a book to another user, or to a friend without an account (a name is enough);
  - record books you borrowed from a friend without an account (who lent it is required);
  - mark books as returned; statuses *On loan*, *Overdue*, *Returned*, *Returned late* are calculated from the dates.
- **Reading:** a reading status for every book (*To read*, *Currently reading*, *Read*, *On hold*, *Abandoned*), a 1–5 star rating, and the full history of status changes.
- **Discover:** search other users, see their public profile and browse their library with availability (*Available*, *On loan*, *Not lendable*). Private data (email, personal notes, who borrowed a book) is never shown to others.

| Loans | Reading | Another user's library |
|---|---|---|
| ![Loans](docs/screenshots/loans.png) | ![Reading](docs/screenshots/reading.png) | ![Discover](docs/screenshots/discover.png) |

---

## Technology

| Part | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.16 (Spring Web, Spring Data JPA / Hibernate, Bean Validation, Spring Security) |
| Database | PostgreSQL 14 or newer |
| Build | Maven |
| Frontend | Plain HTML, CSS and JavaScript, served by Spring Boot (no separate server) |
| Tests | JUnit 5, Mockito, Spring MockMvc; Postman collections for the REST API |

---

## How to run the app

### 1. What you need

- **JDK 21** – check with `java -version`.
- **PostgreSQL 14+** running on your computer (default port `5432`).
- **IntelliJ IDEA** (recommended) – or **Maven 3.9+** if you want to use the command line.
- **Postman** (optional) – to load demo data and test the API.

### 2. Get the code

```bash
git clone https://github.com/dgliga238/personal_library.git
cd personal_library
```

Or in IntelliJ: **File → New → Project from Version Control**, paste the URL above, click **Clone**.

### 3. Create the database

Create an empty database called `pls_db`, for example in **pgAdmin** (right-click *Databases* → *Create* → *Database…*) or with `psql`:

```sql
CREATE DATABASE pls_db;
```

You do **not** need to create any tables: the application runs `src/main/resources/schema.sql` at every start and creates whatever is missing. Running it again is safe; it never deletes data.

### 4. Tell the app your database password

The password is **never** stored in the code. The app reads it from the environment variable `DB_PASSWORD`.

| Variable | Required | Default |
|---|---|---|
| `DB_PASSWORD` | **yes** | – |
| `DB_USERNAME` | no | `postgres` |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/pls_db` |

**In IntelliJ:**

1. Open `src/main/java/com/pls/PlsApplication.java` and click the green ▶ next to `main` once (it will fail without the password – that is expected).
2. **Run → Edit Configurations… → PlsApplication**.
3. In **Environment variables**, enter `DB_PASSWORD=your_postgres_password` and click **OK**.

### 5. Start the app

- **IntelliJ:** run `PlsApplication` (green ▶).
- **Command line** (Maven installed):

  Windows PowerShell:
  ```powershell
  $env:DB_PASSWORD="your_postgres_password"
  mvn spring-boot:run
  ```
  macOS / Linux:
  ```bash
  DB_PASSWORD=your_postgres_password mvn spring-boot:run
  ```

Wait until the console shows `Started PlsApplication in … seconds`.

### 6. Open it in the browser

Go to **http://localhost:8080** and create an account with **"Create one"**, or load the demo data below and log in as one of the demo users.

---

## Demo data (optional)

The Postman collection `postman/PLS-demo-data.postman_collection.json` fills an **empty** database with 5 users, 18 books, loans between them, books borrowed from people without an account, ratings and reading history.

1. Start the app.
2. In Postman: **Import** (or `Ctrl + O`) → choose `postman/PLS-demo-data.postman_collection.json`.
3. Next to the collection click **⋯ → Run collection → Run**. Expected result: **97 requests, 0 failed**.
4. Log in at http://localhost:8080.

| Username | Password | Interesting because |
|---|---|---|
| `irina` | `library1` | lent books (active, overdue, returned late), borrowed books, long reading history |
| `bob` | `library1` | borrowed a book from a friend without an account (overdue) |
| `elena` | `library1` | classics and Romanian authors, an abandoned book |
| `victor` | `library1` | lent books to elena and maria |
| `maria` | `library1` | new user with a small library |

Run it **once**. If one of these usernames already exists, the collection stops at that point. Loan dates are relative to the day you run it, so there is always something on loan and something overdue.

Tip: to be logged in as two users at the same time, use a normal window and a private/incognito window.

---

## Running the tests

### Unit and web-layer tests (no database needed)

- **IntelliJ:** right-click `src/test/java` → **Run 'All Tests'**.
- **Command line:** `mvn test`

### API tests with Postman

`postman/PLS.postman_collection.json` tests every endpoint, including error cases (wrong input → 400, not logged in → 401, someone else's data → 404, business rules → 409).

1. Start the app, import the collection, **Run collection**.
2. Expected result: **67 requests, 110 checks, 0 failed**.

Each run creates its own users (e.g. `anna_482913`, password `secret123`), so it can be run any number of times, also on a database that already contains data.

---

## Design patterns

| Category | Pattern | Where in the code | What it does here |
|---|---|---|---|
| Creational | **Builder** | `domain/entity/Book` (`Book.builder()…build()`), `exception/ApiError` | Creates objects with many optional fields readably |
| Creational | **Abstract Factory** | `mapper/view/LibraryViewFactory`, `OwnerViewFactory`, `PublicViewFactory` | Creates a matching family of views: the owner's (with private data) or the public one |
| Creational | **Factory Method** | `service/loan/LoanFactory`, `RegisteredUserLoanFactory`, `ExternalPersonLoanFactory` | Creates a loan for a registered user or for a person without an account |
| Structural | **Adapter** | `security/SecurityUser` | Adapts our `User` to what Spring Security expects |
| Structural | **Facade** | `service/DiscoveryFacade` | One simple entry point for exploring other users' libraries |
| Structural | **Decorator** | `service/command/LoggingCommandExecutor` (wired in `config/CommandConfig`) | Adds logging around every loan action without changing it |
| Behavioral | **Strategy** | `service/search/CopyFilter` + one class per filter | Each search filter (text, genre, lendable) is its own strategy |
| Behavioral | **Command** | `service/command/LendCopyCommand`, `ReturnLoanCommand` | Each loan action is an object that can be executed (and decorated) |
| Behavioral | **State** | `domain/enums/ReadingStatus` | Every reading status knows which changes are allowed and whether rating is allowed |
| Behavioral | **Observer** | `service/observer/ReadingStatusPublisher`, `ReadingHistoryRecorder` | Every status change is announced; the history recorder saves it |

---

## Project structure

```
src/main/java/com/pls/
├── controller/    REST controllers (presentation layer) – only receive requests and return responses
├── service/       business logic and transactions
│   ├── command/   Command + Decorator (loan actions)
│   ├── loan/      Factory Method (creating loans)
│   ├── observer/  Observer (reading history)
│   └── search/    Strategy (search filters)
├── repository/    Spring Data JPA repositories (persistence layer)
├── domain/        entities and enums (ReadingStatus = State)
├── dto/           request and response objects (what goes in and out of the API)
├── mapper/        entity → DTO conversion (view/ = Abstract Factory)
├── security/      login (SecurityUser = Adapter)
├── exception/     error types and one global handler (JSON errors)
├── validation/    ISBN validation
└── config/        Spring Security and Command/Decorator configuration

src/main/resources/
├── application.properties
├── schema.sql     all tables, constraints and indexes (run at every start)
└── static/        the frontend: index.html, library.html, loans.html, reading.html,
                   discover.html, profile.html, css/, js/ (api.js is the only file that calls the API)

database/schema.sql   copy of the schema for reading or running by hand
postman/              API test collection and demo data collection
```

---

## REST API overview

All endpoints start with `/api/v1`. Everything except registration needs **HTTP Basic** authentication (username or email + password). Errors are returned as JSON with a `message` and, for invalid input, a list of `fieldErrors`.

| Method | Endpoint | What it does |
|---|---|---|
| POST | `/auth/register` | Create an account |
| POST | `/auth/login` | Check the login, return your profile |
| GET / PATCH | `/me` | Your profile / change display name and bio |
| GET / POST | `/me/copies` | List your books (`q`, `genre`, `lendable`, `sort`, `direction`, `page`, `size`) / add a book |
| GET / PUT / DELETE | `/me/copies/{copyId}` | One of your books |
| POST | `/me/copies/{copyId}/loans` | Lend a book (to `borrowerUsername` or `externalName`) |
| POST | `/me/loans/{loanId}/return` | Record that a lent book came back |
| GET | `/me/loans/lent`, `/me/loans/borrowed` | Books you lent / borrowed from users |
| GET / POST | `/me/borrowings` | Books borrowed from people without an account |
| POST | `/me/borrowings/{id}/return` | Mark such a book as given back |
| DELETE | `/me/borrowings/{id}` | Delete such a record |
| GET | `/me/reading` | Your reading list (optional `status` filter) |
| POST | `/me/reading` | Track a book that is not in your library |
| PUT | `/me/reading/{bookId}/status` | Set or change the reading status |
| PUT / DELETE | `/me/reading/{bookId}/rating` | Rate 1–5 / remove the rating |
| GET | `/me/reading/{bookId}/history` | History of status changes |
| GET | `/users?q=` | Search users by username |
| GET | `/users/{username}` | Public profile |
| GET | `/users/{username}/copies` | Browse someone's library with availability |

The Postman collection contains a working example of every request.

---

## Troubleshooting

| Problem | Solution |
|---|---|
| App does not start: `password authentication failed` or `no password was provided` | `DB_PASSWORD` is missing or wrong (step 4). |
| App does not start: `database "pls_db" does not exist` | Create the database (step 3). |
| App does not start: `Connection refused` | PostgreSQL is not running, or not on port 5432 (set `DB_URL`). |
| `Port 8080 was already in use` | Another copy of the app is still running – stop it in IntelliJ. |
| Website says "Cannot reach the server" | The app is not running. |
| No book covers | Covers need internet access and an ISBN; without them a coloured box with the first letter is shown. |
| Demo data stops at the first request | That username already exists in your database. Use an empty database (drop and recreate `pls_db`). |
