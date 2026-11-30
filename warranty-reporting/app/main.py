from pathlib import Path

from fastapi import FastAPI, File, HTTPException, Query, UploadFile

from app.claims import ClaimStore, build_report
from app.models import ClaimsReport, ImportResult, WarrantyClaim

SEED_FILE = Path(__file__).resolve().parent.parent / "data" / "claims.csv"
MAX_UPLOAD_BYTES = 5 * 1024 * 1024

app = FastAPI(title="warranty-reporting", version="0.9.2")
store = ClaimStore()
if SEED_FILE.exists():
    store.load_file(SEED_FILE)


@app.get("/healthz")
def healthz() -> dict[str, str]:
    return {"status": "ok"}


@app.get("/api/v1/claims/{claim_id}", response_model=WarrantyClaim)
def get_claim(claim_id: str) -> WarrantyClaim:
    claim = store.get(claim_id)
    if claim is None:
        raise HTTPException(status_code=404, detail="claim not found")
    return claim


@app.post("/api/v1/claims/import", response_model=ImportResult)
async def import_claims(file: UploadFile = File(...)) -> ImportResult:
    if file.content_type not in ("text/csv", "application/vnd.ms-excel"):
        raise HTTPException(status_code=415, detail="expected a CSV upload")
    payload = await file.read(MAX_UPLOAD_BYTES + 1)
    if len(payload) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="upload too large")
    return store.load_csv(payload.decode("utf-8-sig"))


@app.get("/api/v1/reports/claims-summary", response_model=ClaimsReport)
def claims_summary(model: str | None = Query(default=None), top: int = Query(default=5, ge=1, le=20)) -> ClaimsReport:
    return build_report(store.all(), model=model, top_n=top)
