# charging-notifications

Consumes charging session events from the charging network integration and creates customer notifications (push / email) according to customer preferences.

## Contracts

- Inbound event: `docs/contracts/charging-session-event.v2.schema.json` (example in `docs/examples/`)
- Outbound notification: `docs/contracts/customer-notification.v1.schema.json`

Events are de-duplicated on `eventId`. `SESSION_STARTED` notifications are only sent to customers who opted in.

## Run

```bash
mvn spring-boot:run   # port 8082
curl -X POST localhost:8082/api/v1/charging-events -H 'Content-Type: application/json' \
  -d @docs/examples/session-completed.json
curl localhost:8082/api/v1/customers/CUST-100231/notifications
```

Customer preferences are currently a local stub (`CustomerPreferenceRepository`) until the profile service client lands.
