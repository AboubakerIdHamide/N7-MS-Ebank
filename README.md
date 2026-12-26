# E-Bank microservices

See the [project report](demos/E-Bank-Project-Report.pdf) and [recorded walkthrough](demos/Screencast%20from%202026-12-26%2013-24-36.mp4).

Spring Boot 3.5 / Java 21, Eureka, Gateway, OpenFeign, JPA/H2, Spring AI/MCP,
Angular 21, Keycloak and Groq. This extends the existing course project.

## Demo screenshots

| Client credit request | Adviser credit dashboard | MCP analytics |
| --- | --- | --- |
| ![Angular credit request form](demos/screenshots/01-angular-credit-request.jpg) | ![Adviser credit review dashboard](demos/screenshots/03-adviser-review-dashboard.jpg) | ![Credit request analytics in the bank assistant](demos/screenshots/04-mcp-analytics.jpg) |

## Run the whole project with Docker Compose

Requires Docker Engine and Docker Compose. From this folder, start the full
stack with one command:

```bash
docker compose up --build -d
```

Compose builds the Spring Boot services and Angular app, then starts them with
Keycloak and Kafka. The first build needs Maven, Java and Node base images and
Maven/npm dependencies; total image/dependency downloads exceed 100 MB. It
loads `.env.local` into the bot container when that file exists. Keep that file
local; it is ignored by Git and excluded from Docker build contexts.

Check startup with `docker compose ps` and service output with
`docker compose logs -f`. Open [Angular](http://localhost:4200) once the
services are up. Stop the stack and preserve its demo data with
`docker compose stop`; `docker compose down` also preserves named volumes.
Do not use `docker compose down -v` unless you intend to erase Keycloak and
Kafka data.

### Optional expanded demo data

The extra demo clients, accounts, and credit requests are opt-in. The default
Compose launch does not add them. Enable the expanded local dataset with:

```bash
DEMO_SEED_ENABLED=true docker compose up --build -d
```

This adds Amina, Rachid, and Nadia with pending and decided credit requests.
Decisions are published through Kafka so the linked demo client also gets
unread notifications. Disable the variable for normal runs or GitHub clones.

| Login | Password | Demo identity and role | Account screen |
| --- | --- | --- | --- |
| `client1` | `demo123!` | Yasser El Amrani, CLIENT | ACC-1001 and ACC-1002 |
| `client2` | `demo123!` | Imane Benali, CLIENT | ACC-2001 and ACC-2002 |
| `adviser` | `demo123!` | Othman Admin, ADVISER | All six accounts and Bot navigation |

These are local demonstration identities and credentials, defined in
[keycloak/ebank-realm.json](keycloak/ebank-realm.json). The client login names
stay `client1` and `client2` because the credit fixtures map those users to
customer IDs 1 and 2. The browser uses public
client `ebank-angular` with authorization code + PKCE. Its token stays in memory.
The Angular app and login screen use the Northstar visual theme. The matching
Telegram avatar is [telegram-bot-avatar.svg](angular-front/public/telegram-bot-avatar.svg);
apply it to the bot through BotFather's `/setuserpic` command.
Logout returns to the login page. A client opening `/bot` gets the forbidden page.
The adviser-only Angular chatbot exposes the course banking tools. Clients use
the separate Credit requests screen to submit and track their own requests.

## Groq chatbot and Telegram

1. Create a Groq key at <https://console.groq.com/keys>.
2. In Telegram, use the official `@BotFather`, send `/newbot`, choose a name and
   username, and save its token.
3. Copy `.env.local.example` to `.env.local` and fill the keys there. Keep it local:
   `.env.local` is ignored by Git. Existing `.env.local` files must not be overwritten.

```properties
GROQ_API_KEY=your_key
GROQ_MODEL=openai/gpt-oss-20b
TELEGRAM_BOT_TOKEN=your_token
TELEGRAM_BOT_USERNAME=your_username_without_at
TELEGRAM_ENABLED=true
```

Groq provides an OpenAI-compatible endpoint, so the existing Spring AI OpenAI
adapter is reused with `https://api.groq.com/openai`. No OpenAI account/key is
needed. The model supports tool calling; Groq's free plan has rate limits.
See [compatibility](https://console.groq.com/docs/openai) and
[limits](https://console.groq.com/docs/rate-limits).

Compose starts the bot with the other services when `.env.local` is present.
Use Angular's Bot page as `adviser`. Try “List the customers” and “List bank
accounts”. The model selects MCP tools, which Spring AI executes against the
local services; only prompts and returned tool data go to Groq. Use fictional data.

Telegram is optional (`TELEGRAM_ENABLED=false` by default). With it enabled,
sign in as a client in Angular, open `/credits`, and generate a Telegram link
code. In a private chat, send `/link CODE`; the code expires after 10 minutes
and can be used once. Then send `/credit`, enter the amount and duration, and
send `CONFIRM` after reviewing the summary. `CANCEL` or an interrupted draft
does not create a request. Only the linked private Telegram user can use this
flow. The bot uses MCP tools protected by the `MCP_SERVICE` role; it does not
expose the adviser banking tools to linked clients.
Send `/status` in the private chat to list your own request references, current
statuses, amounts, terms, submission dates, channels, and decision reasons in a
readable multi-line reply. The adviser-only MCP assistant can report the total
request count and status breakdown, plus approved request count and amount for
the current UTC month. Client decision notifications show an unread count in
the navigation; opening Notifications marks the listed updates as seen.
This is the selected project extension.
Discord stays disabled by default; its optional `discord` profile also requires
explicitly enabling its auto-configurations, a token and a private-user allowlist.

Chat memory is separate for each authenticated web subject. MCP calls use the dedicated `ebankbot-service` OAuth client,
`MCP_SERVICE` role and automatic service-token renewal. The fixture secret
`local-demo-bot-secret` can be overridden with `MCP_CLIENT_SECRET`.

## Verify security

With the Compose stack running, from the project root:

```bash
python3 scripts/verify_security.py
python3 scripts/verify_credit_requests.py
```

The script uses local demo client `ebank-test` (password grant, for local checks
only) to get real signed tokens. It verifies:

- Anonymous and invalid-token access returns 401.
- Clients see only their own accounts; cross-client access and writes return 403.
- Advisers can list all accounts and customers.
- Feign forwards the user token when loading customer details.
- Gateway forwards authenticated requests and allows Angular's CORS preflight.
- Credit API verifies client ownership, adviser decisions and dashboard filters.
- Credit MCP rejects anonymous callers; the service account links Telegram and
  submits a confirmed credit request for the linked client.
- The Telegram `/status` extension lists requests for the identity resolved from
  the linked Telegram user; the chat cannot provide another customer's ID.
- Credit requests publish keyed Kafka events; notification-service stores only
  decision events and returns each client's own notifications.
- Replayed decision events are ignored by event ID (unit checked in
  `NotificationServiceTest`).

`verify_credit_requests.py` runs the whole credit path without browser steps:
it links a Telegram identity through MCP, submits requests through MCP and REST,
has the adviser decide them, then polls the notification API through Gateway.
It also checks notification ownership and adviser access denial.

## Architecture

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#F4F7F2","primaryColor":"#FFFFFF","primaryTextColor":"#123D32","primaryBorderColor":"#C7F36A","lineColor":"#204C3D","secondaryColor":"#E8F1EA","tertiaryColor":"#DFF2B7","fontFamily":"Arial","fontSize":"18px"}}}%%
flowchart LR
  client["Client Angular"] -->|"OIDC / PKCE"| keycloak["Keycloak<br/>JWT"]
  adviser["Conseiller Angular"] -->|"OIDC / PKCE"| keycloak
  client -->|"JWT / REST"| gateway["API Gateway"]
  adviser -->|"JWT / REST"| gateway
  gateway --> credit["Credit service<br/>Spring Boot + H2"]
  telegram["Telegram privé"] --> bot["Bot E-Bank"]
  bot -->|"OAuth2 service token / MCP"| tools["Outils MCP<br/>submit / status / analytics"]
  tools --> credit
  credit -->|"JPA"| creditdb[("H2 crédit")]
  credit -->|"après sauvegarde<br/>clé = référence"| kafka[("Kafka<br/>credit-events")]
  kafka -->|"REQUEST_DECIDED<br/>eventId unique"| notifications["Notification service"]
  notifications -->|"enregistrement idempotent"| notifdb[("H2 notifications")]
  gateway -->|"API notification client"| notifications
  classDef actor fill:#FFFFFF,stroke:#C7F36A,color:#123D32,stroke-width:2px
  classDef identity fill:#E8F1EA,stroke:#204C3D,color:#123D32,stroke-width:1.5px
  classDef service fill:#123D32,stroke:#C7F36A,color:#FFFFFF,stroke-width:2px
  classDef infra fill:#FFFFFF,stroke:#204C3D,color:#123D32,stroke-width:1.5px
  class client,adviser,telegram actor
  class keycloak,gateway identity
  class bot,tools,credit,notifications service
  class creditdb,kafka,notifdb infra
  linkStyle default stroke:#204C3D,stroke-width:1.5px
```

The same Mermaid diagram source is available in [demos/architecture.mmd](demos/architecture.mmd).

The app mark is [northstar-mark.svg](angular-front/public/northstar-mark.svg).

The customer and account services seed stable demo records at startup. Yasser's
current account is `ACC-1001` (42,750.50) and savings account is `ACC-1002`
(128,400.00); Imane and Salma each have one current and one savings account.
Account IDs, dates and balances are fixed in
`ebank-service/src/main/java/net/sdia/ebankservice/EBankServiceApplication.java`.
Customer names are seeded in
`customer-service/src/main/java/net/sdia/customerservice/CustomerServiceApplication.java`.

To check manually: log in as client1, confirm two rows and no Bot link, try `/bot`,
log out, then log in as adviser and confirm six rows and the Bot link. Creating
new customer/account rows changes the initial count checks; restart those two
H2 services to restore the fixture. H2 is in-memory and reseeds at restart.

## Local endpoints

| Component | URL |
| --- | --- |
| Keycloak realm | http://localhost:8080/realms/ebank |
| Eureka | http://localhost:8761 |
| Gateway accounts | http://localhost:9999/ebank-service/accounts |
| Gateway customers | http://localhost:9999/customer-service/customers |
| Credit requests | http://localhost:9999/credit-service/credit-requests |
| Angular credit requests | http://localhost:4200/credits |
| Client notifications | http://localhost:4200/notifications |
| Adviser credit review | http://localhost:4200/adviser/credit-requests |
| Gateway chat | http://localhost:9999/ebankbot/chat?query=Hello |
| Customer MCP | http://localhost:9999/customer-service/mcp |
| Account MCP | http://localhost:9999/ebank-service/mcp |
| Notification API | http://localhost:9999/notification-service/notifications |

REST routes require a user bearer token; MCP routes require the service role.
Keep using `localhost:4200`, the origin configured in Keycloak and Gateway CORS.
Only health/info actuator endpoints are exposed. Inside Compose, services use
their service names; the browser uses the published `localhost` ports.

## Final submission check

Before submitting the GitHub repository, run `docker compose up --build -d`,
`python3 scripts/verify_security.py`, `python3 scripts/verify_credit_requests.py`,
and `docker compose ps`. Keep `.env.local` out of Git; Telegram requires the
bot token and its link/confirmation flow, while Kafka and REST checks run
without a Telegram bot token.
