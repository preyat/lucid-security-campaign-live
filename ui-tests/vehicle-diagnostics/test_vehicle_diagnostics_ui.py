import re

from playwright.sync_api import Page, expect

VIN = "SYNEV1AA1RA900101"
REPORT_ID = "DR-2026-11-000184"


def test_upload_view_download(page: Page, base_url, sample_reports, tmp_path):
    page.goto(base_url + "/")
    expect(page.get_by_role("heading", name="Vehicle Diagnostics")).to_be_visible()
    expect(page.locator("#download-link")).to_be_hidden()

    page.locator("#report-file").set_input_files(sample_reports / "air-touring-critical.yaml")
    expect(page.locator("#report-yaml")).to_have_value(re.compile(REPORT_ID))
    page.get_by_role("button", name="Upload report").click()
    expect(page.locator("#upload-result")).to_have_text(f"Uploaded report {REPORT_ID} for VIN {VIN}")

    expect(page.locator("#vin")).to_have_value(VIN)
    expect(page.locator("#health-status")).to_have_text("SERVICE_REQUIRED")
    expect(page.locator("#health-report")).to_have_text(REPORT_ID)
    expect(page.locator("#health-soh")).to_have_text("94.2 %")
    expect(page.locator("#health-critical")).to_have_text("P0AA6")
    rows = page.locator("#reports-body tr")
    expect(rows).to_have_count(1)
    expect(rows.first).to_contain_text("41287")
    expect(rows.first).to_contain_text("P0AA6 [CRITICAL] BMS")
    expect(rows.first).to_contain_text("U0100 [WARNING] VCU")

    page.get_by_role("button", name="Export latest report").click()
    file_name = f"{VIN}-{REPORT_ID}.yaml"
    expect(page.locator("#export-result")).to_have_text(f"Exported {file_name}")
    with page.expect_download() as info:
        page.get_by_role("link", name=f"Download {file_name}").click()
    download = info.value
    assert download.suggested_filename == file_name
    saved = tmp_path / file_name
    download.save_as(saved)
    content = saved.read_text()
    assert f"reportId: {REPORT_ID}" in content
    assert f"vin: {VIN}" in content

    page.locator("#report-file").set_input_files(sample_reports / "healthy.yaml")
    page.get_by_role("button", name="Upload report").click()
    expect(page.locator("#health-status")).to_have_text("OK")
    expect(page.locator("#download-link")).to_be_hidden()


def test_lookup_by_vin_and_errors(page: Page, base_url, sample_reports):
    page.goto(base_url + "/")
    page.get_by_role("button", name="Upload report").click()
    expect(page.locator("#upload-result")).to_have_text("Choose a file or paste a report first.")

    page.locator("#report-yaml").fill("reportId: DR-X\nvin: NOT-A-VIN\ncapturedAt: '2026-11-01T00:00:00Z'\n")
    page.get_by_role("button", name="Upload report").click()
    expect(page.locator("#upload-result")).to_have_text("Upload failed: Invalid VIN: NOT-A-VIN")

    page.locator("#vin").fill("SYNEV1AC3RA900103")
    page.get_by_role("button", name="Load vehicle").click()
    expect(page.locator("#view-error")).to_have_text("No reports for VIN SYNEV1AC3RA900103")
    expect(page.get_by_role("button", name="Export latest report")).to_be_disabled()

    page.locator("#report-yaml").fill((sample_reports / "battery-degraded.yaml").read_text())
    page.get_by_role("button", name="Upload report").click()
    expect(page.locator("#upload-result")).to_contain_text("Uploaded report")
    expect(page.locator("#health-status")).to_have_text("BATTERY_DEGRADED")
    expect(page.locator("#health-critical")).to_have_text("None")
