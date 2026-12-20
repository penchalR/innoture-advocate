# MVP Scope

## In scope (this increment)

1. **Office onboarding and users** – one office (tenant) with seeded admin; admin can create junior advocates and office assistants.
2. **Configurable master data** – case types, courts, case stages, hearing purposes; all managed per office, never hardcoded.
3. **Client register** – create, search, view client with associated cases.
4. **Case register** – full field set from the requirements document, manual create/edit, search and filters (status, court, type, advocate, date), archive/dispose status changes, audit fields.
5. **Daily case diary** – date navigation (yesterday/today/tomorrow/this week/next week/custom), grouping by court, advocate and hearing status, one-tap access to hearing update.
6. **Hearing proceedings** – record proceedings/outcome from the diary; next hearing date and purpose; atomic creation of the next hearing schedule and update of the case master; pending hearing update list; awaiting-next-date list.
7. **Dashboard** – counts for active cases, today/tomorrow/this-week hearings, updated today, pending updates, awaiting next date, overdue tasks, disposed this month, plus court-wise today and advocate-wise workload.
8. **Day summary** – counts and a detail table for any selected date.
9. **Calendar** – month/week/day views over hearing dates, filing deadlines and task due dates.
10. **Tasks** – case-linked tasks with assignee, due date, priority, status, completion remarks.
11. **Documents** – per-case document metadata and upload/download through the backend (local disk profile now, S3-ready storage interface).
12. **Cross-platform client** – one Expo (React Native + TypeScript + Expo Router) app that runs as an Android/iOS app and as a web portal via React Native Web, with bottom navigation: Dashboard, Cases, Diary, Calendar, More.

## Deferred (documented, not built now)

eCourts/CNR integration, cause-list import, client portal, fee/expense/invoice management, AI summaries, voice notes, OCR, WhatsApp Business integration, push notifications (in-app reminders are in scope; device push is deferred), regional languages (i18n scaffolding only), S3/Cognito/Terraform wiring (interfaces are S3-ready and swap-in points are isolated).

## Business rules that must hold in the MVP

- Hearing updates append a proceedings record; history is never overwritten.
- Entering a next hearing date creates exactly one future hearing schedule for the case; duplicates are rejected or ignored idempotently.
- Case master stage, previous/next hearing date, and hearing schedule update in one transaction.
- Completed hearings stay visible on their original diary date forever.
- Cases with a hearing on a past/today date and no proceedings appear under Pending Hearing Updates.
- Completed hearings with no next hearing date appear under Awaiting Next Hearing Date.
- Disposed cases never enter future diary dates unless reopened by an authorized user.
- Every mutation writes an audit row.
- All data access is filtered by the caller's office; cross-office reads/writes are impossible by construction.
