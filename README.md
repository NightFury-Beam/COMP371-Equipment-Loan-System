# Campus Equipment Desk

Equipment Loan System for COMP 371, Fall 2026.

Team: Dhruv Jakhar and Faneesh Juneja.

Students request equipment. Staff approve or reject requests, check equipment out, receive returns and flag overdue loans. The console keeps these workflows small and shows the reason when an action is rejected.

## Project links

- Git repository: https://github.com/NightFury-Beam/COMP371-Equipment-Loan-System
- Technical demonstration video: [Final project demonstration](https://drive.google.com/file/d/1FbJabrW1QEqJOinpQprvIwcIO3LZRRYL/view?usp=sharing)

The Git repository is public and can be viewed without an invitation. The video must be accessible to the instructor, show both members participating, target 8 to 12 minutes and stay within 15 minutes. Do not put the video file in the ZIP.

## Requirements

- Tested with **Eclipse Temurin JDK 21.0.13.1+2-LTS**, Windows x64.
- Maven **3.9.14** was used. A compatible Maven 3.9 installation is required.
- MongoDB Atlas, or a MongoDB replica set that supports transactions. A standalone local MongoDB server is not sufficient for this implementation.
- Maven downloads the pinned MongoDB Java sync driver 5.5.1 and JUnit Jupiter 5.11.4 dependencies. Internet access is needed for the first build and for Atlas.

Verify `java -version` and `mvn -version` both show Java 21. If needed, set `JAVA_HOME` to your JDK 21 folder and put its `bin` directory first on PATH. No Java preview features are used.

## Build and test

From the folder containing `pom.xml`:

```text
mvn clean verify
```

This runs 24 tests and creates `target/equipment-loan-system-1.0.0.jar` with runtime dependencies included. Tests use in-memory repositories and fixed clocks. They require no MongoDB connection, account or environment variable.

Run only the tests:

```text
mvn test
mvn -Dtest=LoanServiceTest test
```

Test reports are generated in `target/surefire-reports`. The tests cover eligibility, duplicate/open-loan limits, competing approvals, due-date boundaries, overdue restrictions, late and invalid returns, rollback and console input errors.

## MongoDB configuration

1. Create an Atlas cluster and a database user with read/write access to the project database. Add your current IP address to Atlas Network Access.
2. Store the Atlas connection URI in an environment variable named `MONGODB_URI`. Replace the password placeholder using your own database credentials. Keep this variable outside the source code and Git.
3. The default database is `comp371_equipment_project`. To select a different database, set `MONGODB_DATABASE` to a name containing only letters, digits and underscores (maximum 60 characters).
4. Open a new terminal after changing persistent environment variables. If you set a Windows user variable and want to use it in an already-open PowerShell session, load it without printing its value:

```powershell
$env:MONGODB_URI = [Environment]::GetEnvironmentVariable('MONGODB_URI', 'User')
```

Do not echo this variable, screenshot the connection configuration, or commit an `.env` file. No real URI is included in this project.

The application creates `students`, `equipment` and `loans` collections when needed. IDs are stored as MongoDB `_id` values. Dates are ISO calendar-date strings, such as `2026-12-02`. The date comes from the computer's default time zone in interactive mode. Checkout and return update the loan and equipment in the same MongoDB transaction.

## Run the application

Persistent mode, with optional sample data on first use:

```text
java -jar target/equipment-loan-system-1.0.0.jar --seed
```

Later runs can omit `--seed`. Seeding adds missing samples; it does not reset existing loans or make checked-out equipment available again.

Offline mode for trying the interface:

```text
java -jar target/equipment-loan-system-1.0.0.jar --memory --seed
```

**Memory mode loses its data on exit. MongoDB mode is the default.** The program never silently falls back to memory when Atlas is unavailable.

Sample students:

| ID | Name | Status |
| --- | --- | --- |
| S101 | Mina Patel | Active |
| S102 | Alex Chen | Active |
| S103 | Sam Wilson | Inactive |

Sample items: CAM01 (Canon camera), CAM02 (Nikon camera), LAP01 (Dell laptop), LAP02 (Lenovo laptop). Cameras have a 3-day loan period and laptops have a 7-day period.

Example interactive path:

1. Choose `1`, enter `*`, and find an available item.
2. Choose `2`, enter `S101` and `CAM01`, then copy the displayed loan ID.
3. Choose `5`, paste that loan ID and enter `a` to approve it. Use `r` and a reason to reject a pending request instead.
4. Choose `6` and paste the ID to check it out. The due date appears.
5. Choose `7` and paste the ID to return it.
6. Choose `3` and enter `S101` to see that student's history, or `11` to see all loans.

Option `8` flags overdue loans. Options `9` and `12` register equipment and students. Role labels organize the menu; authentication and access control are outside this project's scope.

## Reproducible demonstrations

For all five workflows and important rejections without waiting days:

```text
java -jar target/equipment-loan-system-1.0.0.jar --demo
```

This is explicitly an **in-memory scenario with controlled dates**, not Atlas evidence. It shows a camera checked out on December 1, due December 4, and returned late on December 5. The same service and domain classes are used by the interactive application.

For persistence across real application runs, choose a NEW run label each time (letters, digits, hyphens or underscores; maximum 40 characters). Execute these as three separate commands:

```text
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-write my-run-01
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-read my-run-01
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-verify my-run-01
```

The first saves a student, equipment and checked-out loan. The second opens a fresh connection, verifies all three records and returns the loan. The third verifies the returned state and restored availability after another restart. These commands add only records with a `DEMO-` prefix and never clear your database. Repeating the write with the same label is rejected instead of overwriting the earlier run. Retain the same label for the read and verify commands.

## Design and files

- `application/LoanService`: coordinates workflows and cross-record rules; uses repository abstractions.
- `domain/`: immutable Student, EquipmentItem and Loan records; state transitions and validation.
- `domain/policy/`: Strategy interface and camera/laptop policies.
- `repository/`: three repository interfaces plus a transaction boundary.
- `persistence/memory/`: map storage with rollback for tests and offline use.
- `persistence/mongo/`: document conversion, MongoDB operations and transactions.
- `presentation/ConsoleApp`: input and output only.
- `demo/Demo`: repeatable service scenarios and persistence demonstration.
- `docs/uml/`: editable PlantUML sources and rendered diagrams.
- `docs/evidence/`: actual workflow and MongoDB demonstration output captured on December 2, 2026.
- `documentation.pdf`: requirements, use cases, UML, architecture, decisions, tests and traceability.
- `contribution-declaration.pdf`: individual forms with contribution descriptions, understanding examples and typed name/date fields. Both members should review their own declaration before submission.
- `docs/DEMO_GUIDE.md`: recording plan and explanation prompts.

## Rules and limits

There are five core features: request, review, checkout, return and overdue processing. Search, history and registration support those workflows. Open loans include REQUESTED, APPROVED, CHECKED_OUT and OVERDUE; returned and rejected loans do not count toward the limit of three. Approval does not reserve an item. Availability and student eligibility are checked again at checkout. A loan is overdue only after its due date, not on that date. A past-due loan blocks new requests even before the explicit overdue sweep.

This is a single-operator console application for a small campus inventory. Repository queries load collections and filter in memory. Transactions protect related writes, but concurrent multi-client enforcement of the per-student loan limit is not claimed. Multi-user authorization, scheduling, cancellation of approved requests, fines, email and a GUI are outside scope. Do not use real student personal information in the sample environment.

## Troubleshooting

- **Java version/build error:** confirm `mvn -version` uses JDK 21, not another installation on PATH.
- **MONGODB_URI not configured:** create/load the environment variable in the process that runs Java.
- **Database operation failed:** check the database user, password encoding, Atlas IP allowlist, cluster availability and transaction support. The app does not print the private URI or raw driver error.
- **Duplicate demo ID:** choose a new run label for the write step; use that same label for its subsequent steps.
- **No sample rows:** start with `--seed` or register records using the menu.

## Team contributions

The team reports completing the following work over two days. Each member documented their areas and presented half of the demonstration.

| Area | Dhruv Jakhar | Faneesh Juneja |
| --- | --- | --- |
| Requirements and modelling | I developed the request, approval/rejection and checkout requirements, and the request and checkout use cases. | I prepared the initial proposal, developed the return and overdue requirements, and wrote the return use case. |
| Design and architecture | I worked on the loan-duration Strategy, service responsibilities and sequence diagrams. | I worked on loan-state behaviour, repository design, and the activity and state diagrams. |
| Implementation | I implemented the request, approve/reject and checkout workflows and console integration. | I implemented the return and overdue workflows, MongoDB repositories and persistence. |
| Testing and integration | I tested eligibility, loan limits, duplicate requests, approvals and checkout. | I checked returns, overdue processing, state transitions and persistence, including data surviving restart. |
| Documentation and demonstration | I documented these workflows and the Strategy pattern, and presented my half of the demonstration. | I documented these workflows, State and MongoDB, and presented my half of the demonstration. |

## Development history and final handoff

The supplied Checkpoint 1 proposal is the design starting point. No earlier source repository or completed Checkpoint 2/3 submission was supplied. The repository history begins with the final implementation work on December 2, 2026; it does not represent development in earlier weeks.

The final demonstration link is included above. Its Google Drive page opens without sign-in. Before uploading, confirm the video plays for a signed-out viewer, includes both members and stays within 15 minutes. Both members should review their completed declarations. The repository is public and the submission ZIP includes the final document updates.

## References

- Course Project Specification and checkpoint templates, COMP 371 Fall 2026.
- Submitted Equipment Loan System Proposal, November 4, 2026.
- [MongoDB Java driver transactions](https://www.mongodb.com/docs/drivers/java/sync/current/crud/transactions/), used for the session and transaction implementation.
- [Eclipse Temurin archive installation](https://adoptium.net/installation/archives/), used for the portable JDK 21 setup.
