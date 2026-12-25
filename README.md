# E-Bank microservices

For a short recorded walkthrough, see [DEMO_README.md](DEMO_README.md).

Spring Boot 3.5 / Java 21, Eureka, Gateway, OpenFeign, JPA/H2, Spring AI/MCP,
Angular 21, Keycloak and Groq. This extends the existing course project.

## Step 1: run the secured existing application

Requires Java 21, Node 22.12+ (or Node 24), Maven and Docker Compose.
Run backend commands from this folder. Stop running JARs before rebuilding them.

```bash
./mvnw -B package
docker compose up -d keycloak kafka
```

Compose reuses the Keycloak `26.8.1` image and refuses automatic pulls. If the
image is missing on a fresh machine, run `docker compose pull keycloak` first;
that image download can exceed 100 MB. The realm is imported on first startup
and stored in the `keycloak-data` volume.

Start each backend in a separate terminal, in this order:

```bash
java -jar discovery-service/target/discovery-service-0.0.1-SNAPSHOT.jar
java -jar customer-service/target/customer-service-0.0.1-SNAPSHOT.jar
java -jar ebank-service/target/ebank-service-0.0.1-SNAPSHOT.jar
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar
java -jar credit-service/target/credit-service-0.0.1-SNAPSHOT.jar
java -jar notification-service/target/notification-service-0.0.1-SNAPSHOT.jar
```

Wait for startup and Eureka registration before opening Angular:

```bash
cd angular-front
npm ci
npm run build
npm start
```

After the first install, only `npm start` is needed. Open
[Angular](http://localhost:4200) and sign in through Keycloak.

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

From the project root, with Keycloak and the core services running:

```bash
java -jar ebankbot/target/ebankbot-0.0.1-SNAPSHOT.jar
```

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
statuses, channels, and decision reasons. This is the selected project extension.
Discord stays disabled by default; its optional `discord` profile also requires
explicitly enabling its auto-configurations, a token and a private-user allowlist.

Chat memory is separate for each authenticated web subject. MCP calls use the dedicated `ebankbot-service` OAuth client,
`MCP_SERVICE` role and automatic service-token renewal. The fixture secret
`local-demo-bot-secret` can be overridden with `MCP_CLIENT_SECRET`.

## Verify security

With Keycloak and the four core services running, from the project root:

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
flowchart LR
  client[Client Angular] -->|OIDC login| kc[Keycloak]
  client -->|Bearer token| gw[API Gateway]
  adviser[Adviser Angular] -->|Bearer token| gw
  telegram[Private Telegram chat] --> bot[Telegram bot]
  bot -->|MCP with service token| credit[Credit service]
  gw --> credit
  gw --> notify[Notification service]
  credit -->|JPA| cdb[(Credit H2 database)]
  credit -->|keyed credit events| kafka[(Kafka: credit-events)]
  kafka -->|decision events| notify
  notify -->|JPA| ndb[(Notification H2 database)]
  client -->|own notifications| gw
```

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
| Customer MCP | http://localhost:8056/mcp |
| Account MCP | http://localhost:8057/mcp |
| Notification API | http://localhost:9999/notification-service/notifications |

REST routes require a user bearer token; MCP routes require the service role.
Keep using `localhost:4200`, the origin configured in Keycloak and Gateway CORS.
Only health/info actuator endpoints are exposed. Core services register with
`localhost` so Wi-Fi/mobile address changes do not affect local discovery.

## Final submission check

Before submitting the GitHub repository, run `./mvnw -B package`,
`python3 scripts/verify_security.py`, `python3 scripts/verify_credit_requests.py`,
and `cd angular-front && npm run build`. Keep `.env.local` out of Git; Telegram
requires the bot token and its link/confirmation flow, while the Kafka and REST
checks run locally without a Telegram bot token.
