# Your first AI agent in Java with ADK and Gemini

It is one agent with one tool. The tool is a plain Java method. The model decides when
to call it.

| File | What it is |
| --- | --- |
| `LogTriageAgent.java` | The agent: model, instruction and the `countErrors` tool |
| `AgentCliRunner.java` | Lets you chat with the agent in the terminal |
| `Dockerfile` | Runs the agent on Cloud Run |

## What you need

- Java 17 or newer and Maven 3.9+
- A Gemini API key from Google AI Studio (for local runs)
- The `gcloud` CLI and a Google Cloud project (only for Step 4)

## Step 1: Build

```bash
mvn clean compile
```

If Maven cannot find the ADK version, open `pom.xml` and set `adk.version` to the
newest release of `com.google.adk:google-adk`.

## Step 2: Chat in the terminal

```bash
export GOOGLE_API_KEY=your-api-key
mvn -q exec:java -Dexec.mainClass="com.example.agent.AgentCliRunner"
```

Try these:

```
You > How many errors did checkout have in the last 30 minutes?
You > And inventory?
You > Check the last 500 minutes for checkout
You > quit
```

The third question is outside the allowed range. The tool rejects it, and the agent
tells you so.

If you get a "model not found" error, pick a model that your key can use:

```bash
export GEMINI_MODEL=gemini-2.5-flash
```

## Step 3: Use the dev web UI

```bash
mvn -q exec:java \
  -Dexec.mainClass="com.google.adk.web.AdkWebServer" \
  -Dexec.args="--adk.agents.source-dir=target --server.port=8080"
```

Open http://localhost:8080, pick `log_triage_agent`, and ask the same questions.
The UI shows each tool call and what it returned. The UI is for development only.

## Step 4: Deploy to Cloud Run

On Cloud Run the agent does not use an API key. It runs as a service account and calls
Gemini through Vertex AI.

```bash
export PROJECT_ID=your-project-id
export REGION=us-central1
gcloud config set project $PROJECT_ID

gcloud services enable run.googleapis.com cloudbuild.googleapis.com \
  artifactregistry.googleapis.com aiplatform.googleapis.com

# A service account that may call the model, and nothing else
gcloud iam service-accounts create first-agent
export SA=first-agent@$PROJECT_ID.iam.gserviceaccount.com
gcloud projects add-iam-policy-binding $PROJECT_ID \
  --member="serviceAccount:$SA" --role="roles/aiplatform.user"

gcloud run deploy first-agent \
  --source . \
  --region $REGION \
  --service-account $SA \
  --memory 1Gi \
  --set-env-vars "GOOGLE_GENAI_USE_VERTEXAI=TRUE,GOOGLE_CLOUD_PROJECT=$PROJECT_ID,GOOGLE_CLOUD_LOCATION=$REGION" \
  --no-allow-unauthenticated
```

The service is private. To open the UI from your laptop, use the Cloud Run proxy:

```bash
gcloud run services proxy first-agent --region $REGION --port 8080
```

Then open http://localhost:8080. (Stop the local dev UI first if it is still using port 8080.)

## Step 5: Clean up

```bash
gcloud run services delete first-agent --region $REGION --quiet
gcloud iam service-accounts delete $SA --quiet
```

## Good to know

- The `@Schema` descriptions are what the model reads. Clear descriptions lead to
  better tool calls.
- The tool checks its own arguments. Do not rely on the instruction text to keep the
  model inside limits.
- The Dockerfile runs the dev web server so you can see the agent working. For a real
  service you would put your own API in front of the agent.
