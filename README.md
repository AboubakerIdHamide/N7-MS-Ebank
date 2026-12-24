# Bank microservices lesson

The project follows the course videos: customer and account services, Eureka discovery, a Spring Cloud Gateway, and an `ebankbot` that connects Spring AI to the services through MCP.

## Run

Start these from the project root in this order, each in a separate terminal:

```bash
./mvnw -pl discovery-service spring-boot:run
./mvnw -pl customer-service spring-boot:run
./mvnw -pl ebank-service spring-boot:run
./mvnw -pl gateway-service spring-boot:run
./mvnw -pl ebankbot spring-boot:run
```

The chatbot module runs on port `8058`. Set `OPENAI_API_KEY`, `DISCORD_TOKEN`, and `TELEGRAM_BOT_TOKEN` before starting it; the bot integrations need credentials from their respective platforms.

## Milestone 1: core backend smoke test

Requires Java 21. Build all backend modules from this folder:

```bash
./mvnw -B package
```

For this first check, start only the first four services above. Leave `ebankbot`
stopped: testing customer/account APIs does not require AI or bot credentials.
Wait until each service reports that it has started, then check:

```bash
curl -fsS http://localhost:8761/actuator/health
curl -fsS http://localhost:8056/customers
curl -fsS http://localhost:8057/accounts
curl -fsS http://localhost:9999/customer-service/customers
curl -fsS http://localhost:9999/ebank-service/accounts
```

Expected on a fresh start: Eureka health is `UP`, there are three customers and
six accounts, and account responses include a `customer` with the matching ID,
name and email. The Gateway lists should match the direct service lists.
Check the Eureka dashboard for `CUSTOMER-SERVICE`, `EBANK-SERVICE` and
`GATEWAY-SERVICE` with status `UP`. Discovery can take a little time to propagate
after startup; retry the Gateway checks once the services are registered.

The account service resolves `customer-service` through Eureka and calls it using
Feign. Gateway removes the lowercase service-name prefix before forwarding the
request. H2 is in memory: restarting the business services resets their data and
generates new account IDs and balances. Stop each process with Ctrl+C.

Verified on 2026-12-24: backend packaging and the five HTTP checks above passed.
There are currently no automated test sources; packaging alone is not a runtime
test. Angular, AI/MCP conversations and Telegram are separate upcoming checks.

## Milestone 2: Angular account list

With the four core services running, open another terminal in `angular-front`:

```bash
npm ci
npm run build
npm start
```

After dependencies are installed, subsequent starts only need `npm start`.
Open `http://localhost:4200/accounts`: the table should show six seeded accounts.
The request uses `/ebank-service/accounts`, matching Gateway's lowercase discovery
routes. Gateway allows the Angular origin `http://localhost:4200` through its
reactive CORS filter. `@angular/forms` supplies the existing chat form's
`FormsModule` and `ngModel`; chat responses are tested in the next milestone.

If you switch networks while the services are running, restart all four backend
services so Eureka does not retain their old network addresses. For a local-only
demo, the packaged JARs can be started with `--eureka.instance.hostname=localhost`.

Verified on 2026-12-24: Angular builds, Gateway returns HTTP 200 with the Angular
CORS origin, and the browser renders all six seeded account rows.

## Review endpoints

- Eureka dashboard: `http://localhost:8761`
- Customer service: `http://localhost:8056/customers` — [CustomerRestController.java](customer-service/src/main/java/net/sdia/customerservice/web/CustomerRestController.java)
- Account service: `http://localhost:8057/accounts` — [BankAccountRestController.java](ebank-service/src/main/java/net/sdia/ebankservice/web/BankAccountRestController.java)
- Gateway: `http://localhost:9999/customer-service/customers` and `http://localhost:9999/ebank-service/accounts`
- Chatbot: `http://localhost:8058/chat?query=List%20the%20customers` — [EbankAIAgent.java](ebankbot/src/main/java/net/sdia/app/ebankbot/agents/EbankAIAgent.java) and [EbankChatbotController.java](ebankbot/src/main/java/net/sdia/app/ebankbot/controllers/EbankChatbotController.java)
- Swagger UI: `http://localhost:8056/swagger-ui/index.html` and `http://localhost:8057/swagger-ui/index.html`

Key concepts: service discovery, gateway routing, OpenFeign, circuit breakers, MCP tool exposure and discovery, chat memory, and chat clients. MCP tools are annotated in [CustomerService.java](customer-service/src/main/java/net/sdia/customerservice/services/CustomerService.java) and [EBankService.java](ebank-service/src/main/java/net/sdia/ebankservice/services/EBankService.java).
