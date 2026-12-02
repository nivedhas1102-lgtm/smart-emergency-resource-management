# Smart Emergency Resource Finder & Management System

A Java Swing + MySQL desktop application prototype for coordinating emergency requests and maintaining records for hospitals, ambulances and voluntary blood donors.

## Features
- User registration and sign-in (PBKDF2 password hashing)
- Dashboard with key resource/request counts
- Create and view emergency requests with priority and status
- Update request status (Pending, Accepted, In Progress, Completed, Cancelled)
- Manage hospital records and emergency bed counts
- Manage ambulance records and availability
- Manage voluntary blood donor records and blood groups
- JDBC + prepared statements for database access

> **Important:** This is an educational portfolio prototype, not a certified emergency dispatch system. Demo records are fictional. Do not use it to make medical decisions or dispatch emergency services. Real deployment requires verified providers, consent, security review, audit logging, privacy/legal review and live integrations.

## Tech stack
- Java 17
- Java Swing
- MySQL 8+
- JDBC / MySQL Connector/J
- Maven

## Requirements
1. JDK 17 or later
2. MySQL Server 8+
3. Apache Maven 3.8+
4. Visual Studio Code with **Extension Pack for Java** (recommended)

## Setup
### 1. Create the database
Open MySQL Workbench or the MySQL command line and run `database/schema.sql`.

Command line:
```bash
mysql -u root -p < database/schema.sql
```

### 2. Configure database credentials
Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties` and edit:
```properties
db.url=jdbc:mysql://localhost:3306/smart_emergency?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=root
db.password=YOUR_MYSQL_PASSWORD
```
`db.properties` is ignored by Git. Never commit real credentials.

### 3. Open in VS Code
- Extract the ZIP.
- In VS Code choose **File → Open Folder** and select this project folder.
- Install the Extension Pack for Java if prompted.
- Wait for Maven dependencies to download.

### 4. Run
From the project root:
```bash
mvn clean package
java -jar target/smart-emergency-resource-management-1.0.0.jar
```
Alternatively open `src/main/java/com/smartemergency/Main.java` and choose **Run Java** in VS Code.

## First use
- Select **Create an account** on the sign-in screen.
- Register with your name, email and a password of at least 8 characters.
- Sign in and use the left navigation to manage requests and resources.
- A newly registered account has the `USER` role. For this local demo, the dashboard exposes the management screens to signed-in users. Add proper role-based authorization before any real deployment.

## Database tables
- `users`
- `emergency_requests`
- `hospitals`
- `ambulances`
- `blood_donors`

## Suggested GitHub description
A Java Swing and MySQL desktop application prototype for emergency request tracking and resource coordination, featuring hospital, ambulance and voluntary blood donor management.

## Suggested GitHub topics
`java` `mysql` `jdbc` `java-swing` `desktop-application` `emergency-management` `maven`

## Known scope / next improvements
- Add edit/delete operations and pagination for resource records.
- Add role-based authorization and audit history.
- Add donor consent, opt-out and data-retention controls.
- Add validated map/geocoding and verified live resource integrations.
- Add automated tests and database migration tooling.
