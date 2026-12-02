# POL-ENG-005 — Required tests and validation evidence (SYNTHETIC)

Owner: Engineering Excellence (synthetic) · Version 1.3

Every change that remediates a security finding must attach the following to its ticket and merge request.

| Evidence | Required for |
|---|---|
| Passing CI pipeline: build, unit tests, integration tests, security scans | All changes |
| Scanner output **before** (from the ticket) and **after** the change, from the same scanner | Dependency findings |
| Dependency tree before and after (`mvn dependency:tree`, `pip freeze`, or equivalent) | Dependency findings |
| A test that fails before the change and passes after it | Application-code findings |
| Behavioural evidence for code paths with little test coverage, written before the change | Services marked `test_coverage: limited` |
| Contract impact statement (POL-ENG-004) | Any change touching an API, event or serialised output |
| List of residual findings that remain after the change, with tickets | When the scan after the change still reports issues |

Evidence must be real command output. Summaries without the underlying output are not accepted.
