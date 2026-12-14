The app has two folders for backend and frontend that run separately:

- **Backend** — Spring Boot 4.2, Java 21, MySQL. 
- **Frontend** — Vue 3 and Vite. 

⚠️ Start MySQL first, then the backend, then the frontend. 

The browser talks to the backend directly at `http://localhost:8080/api/v1`. 
- Well, I have configured the server side to not throw cors.
	-  CORS on the backend only allows `http://localhost:*` and `http://127.0.0.1:*`.
- I hope port 8080 (backend) and 5173(frontend) is free on your machine, If not we have to change that port accordingly on the project.

⚠️ MYSQL creds are need to be configured at `application.yml.
- The default value  is coded as username: `root` and no password
- No database creation required, I configured the server to autocreate  db.
- Also the tables are configured to auto create with spring jpa.
- Attachments are stored on disk under `backend/uploads/candidates/` no specific configuration are required regarding that.

## What to have installed

| Tool | Version | Check |
| --- | --- | --- |
| Java | 21 | `java -version` |
| Node.js | 18 or newer | `node -v` |
| npm | comes with Node | `npm -v` |
| MySQL | 8 | `mysql --version` or check that the server is listening on port 3306 |

Maven is not required separately. The backend uses the wrapper at `backend/mvnw`.


## 1. Starting the backend

From the project root:

```bash
cd backend
./mvnw spring-boot:run

or you can start the backend by running main function under file CandidateApplication.java in ide.

```

Wait until the log shows the app is up.

## 3. Start the frontend

In a second terminal, from the project root:

```bash
cd frontend
npm install
npm run dev
```

`npm install` is only needed the first time, or after dependencies change.

Open `http://localhost:5173`.

The frontend calls `http://localhost:8080/api/v1` unless `VITE_API_BASE_URL` is set. 
- CORS on the backend allows `http://localhost:*` and `http://127.0.0.1:*`.

## First login

There is no built-in admin user. On the sign-in page, open **Create Organisation**, fill in the organisation and your name, email, and password, and submit. That creates the organisation and an admin account, then signs you in.

Password minimum length is 8 characters.
## Tests

Backend unit tests (MySQL must be running, because the Spring context test connects to it):

```bash
cd backend
./mvnw test
```

## Contact me

- If after everything the app is not booting up, Reach me anytime at 
	- karthifairhawn@gmail.com
	- +91 88388 54240