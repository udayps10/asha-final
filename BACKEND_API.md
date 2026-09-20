# Official backend API

All website and mobile clients use the same Spring Boot backend and MySQL database.

## Officer administration (Head Official only)

- `GET /api/official/officers`: list officer accounts; no password hashes are returned.
- `POST /api/official/officers`: create a pending officer using `name`, `email`, `password`. Passwords must be at least 8 characters and no more than 72 UTF-8 bytes.
- `PATCH /api/official/officers/{uid}/approval`: body `{"approved":true}` (or false).
- `PATCH /api/official/officers/{uid}/enabled`: body `{"enabled":false}` (or true).
- `GET /api/official/officers/assignable`: any approved, enabled official can obtain a name/UID list of eligible officers for SOS assignment.

Approval and enable/disable changes invalidate previous JWTs and browser sessions through an account access version. Re-enabling does not restore old credentials: sign in again. Head Official access cannot be changed through these endpoints. Public registration still creates ordinary users only.

## SOS

- `PATCH /api/sos/{id}/assign`: official-only, body `{"officerUid":"..."}`. Target must be approved and enabled; closed requests cannot be assigned.
- `PATCH /api/sos/{id}/status`: existing endpoint, body `{"status":"ACKNOWLEDGED"}`.
- Responses now include `assignedOfficerUid`, `acknowledgedAt`, `resolvedAt`, and `cancelledAt`.
- Valid transitions: RECEIVED to ACKNOWLEDGED/RESOLVED/CANCELLED; ACKNOWLEDGED to RESOLVED/CANCELLED.
- Direct resolution does not fabricate an acknowledgement time. Existing requests retain null historical timestamps when no actual event time was recorded.

## Activity history (Head Official only)

`GET /api/official/activity?page=0&size=25`

Maximum page size is 100. New successful camp, record, incident, SOS, alert, and officer mutations generate history entries with the authenticated account identifier, action, entity type/ID, and server time. Audit writes share the database transaction with the mutation. Historical changes are not backfilled. Passwords, tokens and submitted request bodies are not logged.

## Incidents (Head Official writes)

- `GET /api/incidents/all`: all incidents.
- `POST /api/incidents`: name, description, severity, district/state, optional coordinate pair.
- `PUT /api/incidents/{id}`: replace editable details; preserves identity and creation metadata.
- `PATCH /api/incidents/{id}/active`: `{"active":false}` closes, true reopens.
- Closing removes the incident from active selection but preserves records. Alerts are controlled independently.

## Dashboard and maps

- `GET /api/official/dashboard`: official summary totals.
- `GET /api/camps/list`: official list including inactive camps and coordinates.
- Existing POST/PUT/DELETE camp APIs support the planned map controls.
- The website frontend remains separate work; these APIs do not themselves render a map.

## Authentication and deployment

Browser login sessions need the CSRF token on API mutations (header `X-XSRF-TOKEN`, or the standard Spring CSRF form field). Mobile bearer tokens do not require cookie CSRF tokens.

Apply Flyway migrations on backend startup: V11 adds SOS assignment; V12 adds account enabled/access-version fields, response timestamps, and activity history. Restarting the server clears old in-memory website sessions. Existing JWTs without an access-version claim are accepted only for version-zero accounts.

No WhatsApp workflow deployment or notification-provider configuration is included in this update.
