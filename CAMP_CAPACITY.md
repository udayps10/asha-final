# Mobile camp capacity

Website and mobile use the same Spring Boot backend and the same MySQL `camps`
table. Flutter's existing SQLite database is a device cache, not a second server.

## Officials

Open **Manage Camps**. Switch between the list and map using the toolbar icon.
Both active and inactive camps are available. Filter by publication or capacity
status, tap a camp, then use Edit to enter maximum capacity and current occupancy.
Available spaces are calculated. Negative counts or occupancy above capacity are
rejected by both the app and the backend.

New camps start inactive. Enable **Active Status** and save to publish the camp's
location and contact information to users. Capacity and occupancy are visible
only to officials, including at the API level. Existing camps keep their current
active status and show "Capacity not set" until a headcount is entered.

Camp edits require a connection to the backend. A failed save leaves the form
open for retry. Existing record/SOS offline queues remain available. Cached camp
records preserve capacity, and successful refreshes retire deactivated camps.

## Database and release

Flyway applies `V10__add_camp_capacity.sql` to the existing MySQL database when
the updated backend starts. Both new columns are nullable to preserve existing
records. The phone's cache upgrades automatically from schema 5 to 6.

Deploy the backend with the app: private camp reads and writes now require the
official's login token. Public camp responses omit the capacity fields. Website
camp search excludes inactive camps as well.

The local debug APK uses `http://127.0.0.1:8080` with Android's existing port
forwarding setup. Run `start-mobile.ps1` with a connected debug-enabled phone, or
install the APK and forward phone port 8080 to the laptop backend.
