# POL-ENG-003 — Approved dependency sources (SYNTHETIC)

Owner: Platform Engineering (synthetic) · Version 2.0

| Ecosystem | Approved source | Notes |
|---|---|---|
| Maven | Maven Central, through the organisation mirror `https://artifacts.cvc.example/maven-central` | Direct access to other repositories is blocked in CI |
| Python | PyPI, through `https://artifacts.cvc.example/pypi/simple` | Use `--require-hashes` for production images |
| Container base images | `registry.cvc.example/base/*` (rebuilt weekly from official upstream images) | — |

Rules:
1. Only released versions may be used. Snapshots, pre-releases, forks and git or URL dependencies need Platform Engineering approval.
2. Versions are pinned: in the Maven `pom.xml` or a managed BOM, and in a lockfile or `requirements.txt` for Python. Version ranges are not allowed.
3. New direct dependencies need a review of their licence (no AGPL), maintenance activity and known advisories.
4. Overriding a version managed by a framework BOM (for example Spring Boot dependency management) is allowed only when it is documented in the change and covered by tests.
5. Internal BOMs and parent POMs must name an owning team in the service catalogue.

> Demo environment note: `artifacts.cvc.example` is fictional. The demo VMs use Maven Central (or a Google Cloud Storage mirror of it) and PyPI directly.
