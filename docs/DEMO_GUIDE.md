# Recording guide for Dhruv and Faneesh

Target 10 to 12 minutes. Both students must speak and explain actual code. This is a rehearsal plan; use your own words. Keep passwords, the URI and account settings out of the recording. A single screen recording with both voices is enough. Do not narrate work you did not personally do.

## Before recording

1. Both members read the requirements and traceability pages in documentation.pdf and run the project.
2. Build once with `mvn clean verify` using JDK 21, then leave a terminal in the project folder.
3. Configure MONGODB_URI without showing it on screen.
4. Prepare two terminal tabs, the PDF, and LoanService.java, Loan.java, LoanStates.java, MongoStore.java and LoanServiceTest.java in the editor.
5. Pick a fresh Mongo demo run label. Reusing an earlier label will be rejected.
6. Agree on the speaking split below and change it if it better reflects what each person understands.

## 0:00 to 1:00 Purpose and scope (Faneesh)

Explain the original proposal: students request campus equipment, staff review and lend it, and overdue equipment blocks further borrowing. Identify the five main workflows. Explain that login, payments, email, reservations and a GUI were deliberately excluded.

## 1:00 to 4:00 Interactive workflows (Dhruv)

Run `java -jar target/equipment-loan-system-1.0.0.jar --memory --seed`.

- Search using option 1 and `*`.
- Request CAM01 as S101 using option 2. Copy the printed loan ID.
- Try returning this loan using option 7 before approval/checkout. Show the rejection.
- Approve it using option 5 (`a`), then check it out using option 6.
- Request CAM01 as S102. Show the unavailable-item rejection.
- Return the checked-out loan using option 7 and show history using option 3.
- Exit with 0. Explain that this first part is offline mode.

## 4:00 to 5:00 Overdue and policy behaviour (Faneesh)

Run `java -jar target/equipment-loan-system-1.0.0.jar --demo`.
Explain the controlled dates printed by the scenario. Point to the three-day camera deadline, overdue transition, rejected request, late return and restored eligibility. This uses a fixed clock to avoid waiting three days. Do not describe this as an Atlas run.

## 5:00 to 6:30 MongoDB persistence (Dhruv)

Run each command separately with the SAME new label:

```text
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-write recording-01
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-read recording-01
java -jar target/equipment-loan-system-1.0.0.jar --mongo-demo-verify recording-01
```

Explain that each command starts a different Java process. The first stores three records; the next reads them and returns the loan; the last proves that the update also survived a restart. If showing Atlas collections, show the three records without opening connection credentials.

## 6:30 to 8:00 Tests and requirement trace (Faneesh)

Run `mvn -Dtest=LoanServiceTest test` and show the passing result.
Open `competingApprovalsCannotCheckOutSameItem` and explain its setup, action and assertions. Trace F3 / UC-03 through the checkout sequence diagram, LoanService.checkOut, the availability check and this test. Explain that two pending approvals may exist, but only the first checkout can take the equipment.

## 8:00 to 10:30 Architecture and patterns (both)

- Faneesh: follow ConsoleApp -> LoanService -> repository interfaces on the package diagram. Explain how memory and Mongo implementations can be exchanged.
- Dhruv: show LoanPeriodPolicy and the two implementations; explain why the service does not contain camera/laptop duration conditionals.
- Faneesh: show Loan.approve and RequestedState; explain why approving a returned loan fails through the state's default invalid action.
- Dhruv: show MongoStore.transaction and the two saves in checkOut. Explain why both the loan and equipment must commit together.

## Final minute

State the single-console scope and any remaining limitations honestly. Each member briefly states their actual contribution. Finish by showing where build instructions, tests, UML and traceability are located.

## After recording

Upload the video to a service you control. Use an unlisted link or sharing permissions that allow the instructor to view it. Test the link in a signed-out/private window or with the intended viewer's access. Replace the README video placeholder and review both completed contribution forms. If any form changes, export/merge it again as contribution-declaration.pdf. Rebuild the submission ZIP after adding the video link. Never invent a video URL or claim that access was verified before testing it.
