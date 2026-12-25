# E-Bank demo recording

Target length: **4–5 minutes**. This walkthrough shows one client's Angular
request and Telegram conversation moving through MCP, adviser review, Kafka
notification delivery, and the service registry.

## Open these screens

- [Client accounts](http://localhost:4200/accounts)
- [Credit requests and Telegram linking](http://localhost:4200/credits)
- [Adviser credit review](http://localhost:4200/adviser/credit-requests)
- [Adviser MCP assistant](http://localhost:4200/bot)
- [Client notifications](http://localhost:4200/notifications)
- [Eureka service registry](http://localhost:8761)

If the page does not load, start the services using the setup in
[README.md](README.md). Telegram steps require the bot service and configured
Telegram token to be running.

## Recording sequence

| Time | What to show |
| --- | --- |
| 0:00–0:20 | Sign in as `client1` / `demo123!` (Yasser El Amrani). Show his two accounts, then open `/credits`. |
| 0:20–0:55 | Submit `85,000` for `36` months in Angular. Confirm it and point out its reference and `ANGULAR` channel. |
| 0:55–2:00 | Generate the Telegram link code. In the private bot chat send `/link CODE`, `/credit`, enter `120000` and `48`, and confirm. Send `/status` and point out the Telegram request. This is the live Telegram-to-MCP path. |
| 2:00–2:55 | Sign in as `adviser` / `demo123!` (Othman Admin). In `/adviser/credit-requests`, show both channels and accept the Telegram request with reason `Demo approval after income review`. |
| 2:55–3:30 | Open `/bot` and ask **“List the customers and their bank accounts.”** Explain that the adviser assistant invokes the secured MCP tools. |
| 3:30–4:05 | Return as `client1`; show the decision in `/notifications` and the updated request in `/credits`. The notification demonstrates Kafka delivery. |
| 4:05–4:25 | Open Eureka at `http://localhost:8761` and briefly show the registered services. Close with the two submission channels sharing the same credit workflow. |

The project has no Kafka web console. Show the notification arriving in Angular
as the visible result of the Kafka event flow.

## Before recording

- Make sure the backend, Angular, Kafka, Keycloak and Telegram bot are running;
  the start commands are in the main README. For the MCP chat segment, make
  sure the `ebankbot` service and Groq settings are ready too.
- Use the local seeded accounts: `ACC-1001` (Yasser current, 42,750.50) and
  `ACC-1002` (Yasser savings, 128,400.00).
- Confirm the Telegram bot is linked to Yasser before recording. If already
  linked, skip the code step and start at `/credit`.
- Credit requests and notifications use in-memory H2 databases. Restarting
  those services resets them; the named customer and account fixtures reseed.
- Keep the video focused on the app. Do not show API keys, bot tokens, or
  `.env.local`.
