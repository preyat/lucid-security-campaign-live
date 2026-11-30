from tests.test_reports import CSV


def test_healthz(client):
    assert client.get("/healthz").json() == {"status": "ok"}


def test_seeded_claims_are_queryable(client):
    report = client.get("/api/v1/reports/claims-summary").json()
    assert report["claim_count"] >= 60
    assert len(report["top_components"]) == 5


def test_import_csv_upload(client):
    response = client.post(
        "/api/v1/claims/import",
        files={"file": ("claims.csv", CSV.encode(), "text/csv")},
    )
    assert response.status_code == 200
    assert response.json() == {"imported": 4, "rejected_rows": []}
    claim = client.get("/api/v1/claims/WC-2026-900003").json()
    assert claim["model"] == "Meridian"
    assert claim["status"] == "APPROVED"


def test_import_rejects_non_csv(client):
    response = client.post("/api/v1/claims/import", files={"file": ("claims.json", b"{}", "application/json")})
    assert response.status_code == 415


def test_unknown_claim_returns_404(client):
    assert client.get("/api/v1/claims/WC-2026-999999").status_code == 404
