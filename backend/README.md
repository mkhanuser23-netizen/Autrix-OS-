# AUTRIX assistant backend

The AUTRIX app never contains an AI API key. It sends short questions to this small server, which calls Claude and returns a one- or two-sentence reply for the head unit to speak.

## Run

```bash
cd backend
npm install
ant auth login   # or set ANTHROPIC_API_KEY
AUTRIX_DEVICE_TOKEN=choose-a-long-random-token npm start
```

| Variable | Purpose |
|---|---|
| `ANTHROPIC_API_KEY` | API key (or use an `ant auth login` profile). Server-side only. |
| `AUTRIX_DEVICE_TOKEN` | Optional shared token the head unit must send. |
| `AUTRIX_MODEL` | Defaults to `claude-opus-5-5`. |
| `PORT` | Defaults to 8787. |

Point the app at it when building:

```bash
./gradlew assembleRelease -Pautrix.backendUrl=https://your-server.example -Pautrix.deviceToken=...
```

## What it sends and keeps

- Only the question and a few context fields (driving or parked, local time, weather summary, live fuel %, current track). No location.
- Nothing is stored. Requests are rate-limited to 20 per minute per address.
- Refusals fall back automatically; replies are short and plain for text-to-speech.

A token built into an APK can be extracted, so treat it as a speed bump: keep rate limits on and rotate it if it leaks.

`npm test` runs the unit tests (no API calls).
