# POL-ENG-004 — API and event contract compatibility (SYNTHETIC)

Owner: Architecture Guild (synthetic) · Version 1.1

1. Published contracts live in the service repository: OpenAPI or a documented REST API, JSON Schema for events (`docs/contracts/`).
2. Within a major version, changes must be **backward compatible**:
   - Allowed: new optional fields, new endpoints, new enum values that consumers are documented to tolerate.
   - Not allowed: removing or renaming fields, changing types or formats, making optional fields required, changing status codes or error shapes for existing requests.
3. A change that tightens input validation, such as rejecting values that were accepted before, counts as a behaviour change. It must be listed in the change description, with the consumer impact assessed.
4. Breaking changes need a new major version (`/api/v2`, `*.v3.schema.json`), a deprecation window of at least 90 days, and notice to every consumer in the service catalogue.
5. Dependency upgrades must not change a contract's serialised output (field names, date formats, null handling) unless point 3 or 4 is followed.
