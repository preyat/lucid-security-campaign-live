# POL-SEC-006 — Human approval and escalation (SYNTHETIC)

Owner: Product Security (synthetic) · Version 1.0

## Every merge to a protected default branch needs
- one approval from a human member of the owning team (CODEOWNERS), and
- a successful pipeline.

Automated contributors, including AI agents such as Devin, may open merge requests. They may not approve, merge, change branch protection or change CI security jobs.

## Additional approval from Product Security is required when
- a finding is marked *Accepted risk*, *Won't fix* or *False positive*;
- a remediation target in POL-SEC-001 will be missed;
- a change weakens a security control: TLS or certificate verification, authentication, authorisation, input validation, or scanner configuration;
- a fix requires a major framework upgrade or a breaking contract change.

## Stop and escalate instead of changing code when
1. The service catalogue has no owner, or no deployment or exposure information, for the affected service or integration.
2. The finding depends on infrastructure or configuration that is not in the repository, such as certificates, CA bundles, network topology or a service mesh.
3. Fixing it could break a consumer or upstream system you cannot test.
4. Two sources of truth disagree, for example the catalogue and the code.

An escalation records the open question, who was asked, and the date. Until it is answered, the ticket stays *Blocked – needs owner*.
