# E-Bank demo recording

Target length: **4–5 minutes**. This walkthrough shows one client's Angular
request and Telegram request moving through adviser review to a notification.

## Open these screens

- [Client accounts](http://localhost:4200/accounts)
- [Credit requests and Telegram linking](http://localhost:4200/credits)
- [Adviser credit review](http://localhost:4200/adviser/credit-requests)
- [Client notifications](http://localhost:4200/notifications)

If the page does not load, start the services using the setup in
[README.md](README.md). Telegram steps require the bot service and configured
Telegram token to be running.

## Recording sequence

1. **Introduce the app (20–30 sec).** Sign in as `client1` / `demo123!` (Yasser
   El Amrani). Show his two seeded accounts on `/accounts`, then open `/credits`.
2. **Submit from Angular (35–45 sec).** Request `85,000` for `36` months. Review
   and confirm it. Point out the request reference and `ANGULAR` channel in the
   applications list.
3. **Link and submit from Telegram (60–75 sec).** On `/credits`, generate a
   Telegram link code. In the private bot chat, send `/link CODE`, replacing
   `CODE` with the displayed one-time code. Send `/credit`, enter `120000` and
   `48`, then send `CONFIRM` after reviewing. Send `/status` and show both of
   Yasser's request references and their `PENDING` state.
4. **Review as Othman (50–60 sec).** Sign out, then sign in as `adviser` /
   `demo123!` (Othman Admin). Open `/adviser/credit-requests`. Point out both
   requests in the same queue and their `ANGULAR` / `TELEGRAM` channels. Accept
   the Telegram request with reason `Demo approval after income review`.
5. **Show the result as Yasser (35–45 sec).** Sign out and return as
   `client1` / `demo123!`. Open `/notifications` to show the decision delivered
   through Kafka, then `/credits` to show the request status and decision note.
6. **Close (10 sec).** Say the same secured credit service handles both entry
   channels and that only the adviser can record the decision.

## Before recording

- Make sure the backend, Angular, Kafka, Keycloak and Telegram bot are running;
  the start commands are in the main README.
- Use the local seeded accounts: `ACC-1001` (Yasser current, 42,750.50) and
  `ACC-1002` (Yasser savings, 128,400.00).
- Confirm the Telegram bot is linked to Yasser before recording. If already
  linked, skip the code step and start at `/credit`.
- Credit requests and notifications use in-memory H2 databases. Restarting
  those services resets them; the named customer and account fixtures reseed.
- Keep the video focused on the app. Do not show API keys, bot tokens, or
  `.env.local`.
