# InsightForge — Java MVP

A small Java 17 command-line prototype for exploring messy school-enrolment data. It supports read-only SQLite queries, missing-value checks, duplicate detection, enrolment-decline checks, district averages, and an optional OpenAI-compatible model endpoint.

## Requirements
- Java 17+
- Maven 3.8+
- Internet only if you configure a hosted model endpoint.

## Run
From this folder:
```bash
mvn clean package
java -jar target/insightforge-1.0.0.jar
```
The app creates `insightforge.db` on first run. Type `exit` to quit.

## Demo questions
- `Show missing values`
- `Find duplicate rows`
- `Which schools have falling enrolment from 2022 to 2024?`
- `Average enrolment by district`
- `Show all records`
- `Predict next year's enrolment` (should refuse rather than fabricate a forecast)

## Optional model integration
Without environment variables, the app uses limited rule-based demo patterns. For more flexible natural-language-to-SQL, set:
- `OPENAI_BASE_URL` — base URL of an OpenAI-compatible API, without `/chat/completions`
- `OPENAI_MODEL` — the provider's exact model identifier
- `OPENAI_API_KEY` — API key

Use only an open-weight model with **8B parameters or fewer** to comply with the stated hackathon constraint. Verify the selected model and provider terms before the demo. Do not commit the API key to Git or include it in screenshots. For a local OpenAI-compatible server, set the base URL to that server's address.

macOS/Linux example:
```bash
export OPENAI_BASE_URL="https://YOUR-PROVIDER.example/v1"
export OPENAI_MODEL="YOUR-ELIGIBLE-OPEN-WEIGHT-MODEL"
export OPENAI_API_KEY="YOUR_API_KEY"
mvn clean package
java -jar target/insightforge-1.0.0.jar
```

Windows PowerShell example:
```powershell
$env:OPENAI_BASE_URL="https://YOUR-PROVIDER.example/v1"
$env:OPENAI_MODEL="YOUR-ELIGIBLE-OPEN-WEIGHT-MODEL"
$env:OPENAI_API_KEY="YOUR_API_KEY"
mvn clean package
java -jar target/insightforge-1.0.0.jar
```

## Safety / current limitations
- SQL is restricted to read-only SELECT/WITH statements, with a timeout and row cap.
- The model integration is optional; if not configured, only the listed demo patterns work.
- This is a prototype, not a production security boundary. Review and test generated SQL before using with valuable data.
- Sample data is synthetic and intentionally includes missing values and a duplicate row.
- For the hackathon, demo the uncertainty/refusal behavior honestly; do not claim forecasting is implemented.
