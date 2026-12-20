# UI Wireframes

Low-fidelity wireframes for every screen in the Expo client (mobile-first, mirrored on web via React Native Web). Theme: white background, navy `#0f2a5c` primary and headers, gold `#c9a227` accents/actions, large readable text. Each wireframe names the route that implements it under `app/src/app/`.

## Bottom navigation (all tabs)

```
+--------------------------------------------------+
|                                                  |
|               ( screen content )                 |
|                                                  |
+--------------------------------------------------+
|  [Dashboard] [Cases] [Diary] [Calendar] [More]   |  <- navy bar, gold active icon
+--------------------------------------------------+
```

Route: `src/app/(tabs)/_layout.tsx`

## Login

Route: `src/app/login.tsx`

```
+--------------------------------------------------+
|                 ADVOCATE OFFICE                   |
|            navy splash, gold rule                 |
+--------------------------------------------------+
|  Email                                     [    ]|
|  Password                                  [    ]|
|  ( Sign in )                                      |  <- gold button
|  error message area (red, hidden until failure)  |
+--------------------------------------------------+
```

## Dashboard

Route: `src/app/(tabs)/index.tsx`

```
+--------------------------------------------------+
|  Dashboard                                        |
+--------------------------------------------------+
| +--------------+ +--------------+ +-------------+ |
| | Active cases | | Today        | | Tomorrow    | |
| |     12       | | hearings  3  | | hearings 2  | |
| +--------------+ +--------------+ +-------------+ |
| +------------+ +--------------+ +----------------+|
| | This week  | | Updated      | | Pending       ||
| | hearings 6 | | today     3  | | updates    2  ||
| +------------+ +--------------+ +----------------+|
| +------------+ +--------------+ +----------------+|
| | Awaiting   | | Filing       | | Overdue       ||
| | next date 1| | deadlines 1  | | tasks      1   ||
| +------------+ +--------------+ +----------------+|
| | Disposed this month              1            | |
| +------------------------------------------------+|
|  Today by court                                   |
|   High Court Bench, Madurai          2 hearings   |
|   District Court, Salem             1 hearing    |
|  Advocate workload                                |
|   Meera Advocate          4 cases · 3 upcoming     |
+--------------------------------------------------+
```
Every card is pressable and navigates to the matching filtered list (cases list, diary day, pending updates, awaiting next date, tasks).

## Cases

Route: `src/app/(tabs)/cases.tsx` (list), `src/app/case/new.tsx`, `src/app/case/[id].tsx` (detail), `src/app/case/[id]/edit.tsx`

```
+--------------------------------------------------+
|  Cases                       ( + New case )      |
+--------------------------------------------------+
|  [ search case no / CNR / client / party   ]     |
|  (chips: Active · Disposed · court · type ·      |
|   stage · advocate · priority)                    |
+--------------------------------------------------+
|  WP 78/2024   Petitioner vs State      [ACTIVE] |
|   High Court · Evidence · next 2026-12-23        |
|  OS 112/2023  Trust vs Trustee          [STAYED]|
|   District Court · Arguments                     |
|  ... pull-to-refresh, paged "Load more"          |
+--------------------------------------------------+
```

Detail page sections, in order: header (case number, title, status/stage/priority badges), Overview card (all register fields incl. client block with tap-to-call), Hearings timeline, Latest proceedings, Proceedings history, Tasks, Documents (with Upload button), Notes (add note inline), admin-only Status actions.

## Diary — the core screen

Route: `src/app/(tabs)/diary.tsx`, day drill-down `src/app/day/[date].tsx`, update flow `src/app/hearing/[id].tsx`, lists `src/app/diary/pending.tsx` and `src/app/diary/awaiting.tsx`

```
+--------------------------------------------------+
|  Case Diary                                      |
+--------------------------------------------------+
| (Yesterday)(Today)(Tomorrow)(This wk)(Next wk)   |
|  date: [ 2026-12-17 ]  (custom date entry)       |
|  group by: ( court )( advocate )( status )       |
+--------------------------------------------------+
|  Pending updates: 2  >      Awaiting date: 1  >  |  <- gold links
+--------------------------------------------------+
|  High Court Bench, Madurai — Hall 3               |
|  +----------------------------------------------+|
|  | WP 78/2024 · Petitioner vs State            ||
|  | client: Sujatha Devi  ( tap to call )        ||
|  | stage: Evidence · purpose: Arguments         ||
|  | advocate: Meera · prev: evidence recorded    ||
|  | [SCHEDULED]                  ( Update hearing )|
|  +----------------------------------------------+|
|  District Court, Salem — Hall 1                   |
|  +----------------------------------------------+|
|  | CD 9/2024 · ...                 [COMPLETED]  ||
|  +----------------------------------------------+|
+--------------------------------------------------+
```

Hearing update form (opened directly from the row; every field optional except proceedings and outcome):

```
+--------------------------------------------------+
|  Update hearing — WP 78/2024 · 2026-12-17        |
+--------------------------------------------------+
|  Attended advocate        [ select ]             |
|  Proceedings *            [ multiline   ]        |
|  Court directions         [ multiline   ]       |
|  Outcome *                [ select 10 values ]    |
|  Case stage               [ select ]             |
|  Next hearing date        [ YYYY-MM-DD ]         |
|  Next hearing purpose     [ select ]             |
|  Documents required       [ text ]               |
|  Filing deadline          [ YYYY-MM-DD ]         |
|  Follow-up actions       [ multiline ]          |
|  Remarks                 [ multiline ]          |
|  ( Save hearing update )            <- gold      |
+--------------------------------------------------+
```
On save the diary, dashboard, case and task queries invalidate; the row flips to COMPLETED and the case moves to the chosen next date.

## Calendar

Route: `src/app/(tabs)/calendar.tsx`

```
+--------------------------------------------------+
|  Calendar          ( < December 2026 > )         |
+--------------------------------------------------+
|  M  T  W  T  F  S  S                             |
|  .  .  .  .  17• 18• 19  20 21• 22              |
|     ^hearing(dot-navy) ^deadline(dot-gold)       |
|  completed hearings show a muted check dot       |
+--------------------------------------------------+
|  legend: [hearing] [deadline] [task due]          |
|  tap a date -> full day diary list                |
+--------------------------------------------------+
```

## More

Route: `src/app/(tabs)/more.tsx`, sub-screens `src/app/tasks.tsx`, `src/app/clients.tsx`, `src/app/client/[id].tsx`, `src/app/summary/[date].tsx`, `src/app/admin/users.tsx`, `src/app/admin/reference.tsx`, `src/app/case/[id]/documents.tsx`

```
+--------------------------------------------------+
|  More                                            |
+--------------------------------------------------+
|  Tasks        overdue · open · done   ( > )      |
|  Clients      client register        ( > )       |
|  Day summary  totals + detail table  ( > )       |
|  Documents    per-case uploads       ( > )       |
|  -------------------------------------------     |
|  Office users (admin)                 ( > )      |
|  Reference data (admin)               ( > )      |
|  Logout                                          |
+--------------------------------------------------+
```

Day summary screen shows the nine totals as cards (scheduled, attended, not conducted, updated, adjourned, disposed, next dates assigned, awaiting next date, pending updates) and the detail table rows: case number, court, client, outcome, next hearing date, next purpose, remarks.

Document screen: document-type field, file chooser (native picker / web input), upload button, stored list with metadata and time-limited download link.
