# SpaceRent

GitHub: https://github.com/danchik312/SpaceRent

Build and run

Use JDK 21 and Maven 3.9.
Download all dependencies from Maven.
launch com.example.demo.DemoApplication
Open http://127.0.0.1:8080/


Admin panel:
http://127.0.0.1:8080/admin
login: admin
password: Admin123
For existing staff records without credentials, use Managers -> Edit to set a password.

Manager:
login: M1
Password: Manager22

Routes
Method Path  Access and behavior
GET / — Public catalog, search, filters and sorting.

GET, POST /apply — Open and submit a rental application.

GET, POST /track — Check application status.

GET, POST /login — Manager login.

POST /logout — Sign out.

GET /admin — Administrator login and dashboard.

GET /manager — Manager's assigned requests.

GET /manager/pending — Number of pending requests.

GET /list/ — Display management lists.

GET /building/ — View building information.

GET /form/ — Open a form to create or edit a record.

POST /save/ — Save a record.

POST /delete/ — Delete a record.

POST /decision — Approve or reject a rental request.

GET, POST /api/apartments — View or create rental spaces.

GET, PUT, DELETE /api/apartments/ — View, update or delete a rental space.


Sections are buildings, spaces, tenants, managers, requests and contracts. All management and API routes require a staff session. Only administrators can use the API, forms, saves and deletes. Managers have access to their inbox, decisions and the shared read-only contract list. State-changing requests require CSRF tokens. Thymeleaf forms include them automatically.

WebController renders Thymeleaf views. BuildingService validates space capacity and dates and creates contracts on approval. PropertyRepository is implemented with JdbcTemplate. H2 stores data in db/spacerent.mv.db. schema.sql and data.sql initialize a new database once. The end date is exclusive. Upcoming contracts block overlapping dates and count as occupied only once they start.
