# warranty-reporting

Warranty claim intake and reporting API.

```bash
uv venv --python 3.11 .venv
uv pip install --python .venv/bin/python -r requirements.txt
.venv/bin/python -m pytest
.venv/bin/uvicorn app.main:app --reload
```

`requirements.txt` is generated from `pyproject.toml` with `uv pip compile pyproject.toml --extra dev --python-version 3.11 -o requirements.txt`.

Seed data in `data/claims.csv` is synthetic; regenerate with `python data/generate_claims.py`.

Parts re-pricing uses the parts pricing service (`PARTS_PRICING_URL`, `PARTS_PRICING_CA_BUNDLE`).
