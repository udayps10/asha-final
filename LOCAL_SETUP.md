# Local Windows setup

Run these commands from this project in PowerShell:

```powershell
# Enter existing MySQL and MinIO credentials locally (never in chat).
.\setup-local-secrets.ps1
# Start MinIO and AI in the background, then the backend in this terminal.
.\start-asha.ps1
```

For a local password window, run
`powershell -ExecutionPolicy Bypass -STA -File .\setup-local-secrets.ps1 -Gui`.
To correct a rejected database login, add `-UpdateDatabaseLogin`.

In a second terminal, run ` .\start-flutter.bat ` to launch the Windows app.
Check service ports and credential presence with ` .\start-asha.ps1 -Component check `.

For a connected Android phone with USB or wireless debugging authorized, run
`.\start-mobile.ps1` instead. It connects the phone's port 8080 to the computer
and builds and launches the app. Keep the debugging connection active. This
mode uses `http://127.0.0.1:8080` on the phone and works with the default local
media URL. The website is available on the computer at `http://localhost:8080`.

The setup stores Windows-account-encrypted credentials in ignored `.local/*.secret`
files. `.local/config.json` holds non-secret machine settings, including
`MINIO_EXE` and `MINIO_DATA_DIR`. Existing MinIO data is reused. Service output is
written to `.local/minio.log`, `.local/minio.error.log`, `.local/ai.log`, and
`.local/ai.error.log`. Keep the backend terminal open while using the app.

The AI service uses `ai-service/.venv`, not the global Python installation.
To recreate its environment:

```powershell
python -m venv ai-service/.venv
.\ai-service\.venv\Scripts\python.exe -m pip install -r ai-service/requirements-dev.txt
```

IntelliJ's Temurin Java 25 is selected from the user's `.jdks` folder when `JAVA_HOME`
is unset; an explicitly configured `JAVA_HOME` takes precedence. The project uses
an ignored local Gradle cache and a short Windows temporary path for Java sockets.
IntelliJ settings are unaffected.

Firebase notifications default to disabled. To enable Android push delivery,
configure Firebase credentials and the Android `google-services.json` described
in README.md. Those credentials are not needed for basic local startup.

For a physical Android phone without the debugging connection, set `MEDIA_BASE_URL` in `.local/config.json` and
Flutter's `API_BASE_URL` to the computer's reachable LAN URL instead of localhost.
The Android debug APK has been built and installed using the current SDK.

SOS needs the phone's Location setting enabled and location permission granted
to Aasha. Requests are received by this project's backend and shown in its
official dashboard. They do not contact an external emergency dispatch service.

A clearly labeled `Local demo - test only` incident is available for local
testing. No emergency alerts or outgoing notifications were created for it.

The AI health endpoint reports process availability. Models are loaded lazily;
their first use may download weights and take longer than a normal request.
