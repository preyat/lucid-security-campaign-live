"""Starts the vehicle-diagnostics jar on a free port for browser tests.

Build the jar first: (cd vehicle-diagnostics && mvn -B -DskipTests package).
Set VD_BASE_URL to test an already running service instead.
Set PLAYWRIGHT_CHROME_PATH to launch an installed Chrome instead of Playwright's bundled Chromium.
"""
import os
import socket
import subprocess
import time
import urllib.request
from pathlib import Path

import pytest

SERVICE_DIR = Path(__file__).resolve().parents[2] / "vehicle-diagnostics"
SAMPLE_REPORTS = SERVICE_DIR / "src" / "test" / "resources" / "reports"


def _free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def _wait_until_up(url, proc, timeout=90):
    deadline = time.time() + timeout
    while time.time() < deadline:
        if proc is not None and proc.poll() is not None:
            raise RuntimeError(f"vehicle-diagnostics exited with code {proc.returncode}")
        try:
            with urllib.request.urlopen(url, timeout=2) as r:
                if r.status == 200:
                    return
        except OSError:
            pass
        time.sleep(0.5)
    raise RuntimeError(f"vehicle-diagnostics did not start at {url} within {timeout}s")


@pytest.fixture(scope="session")
def sample_reports():
    return SAMPLE_REPORTS


@pytest.fixture(scope="session")
def base_url(tmp_path_factory):
    if os.environ.get("VD_BASE_URL"):
        yield os.environ["VD_BASE_URL"].rstrip("/")
        return
    jars = [j for j in (SERVICE_DIR / "target").glob("vehicle-diagnostics-*.jar") if not j.name.endswith(".original")]
    if not jars:
        pytest.exit("No jar in vehicle-diagnostics/target; run: (cd vehicle-diagnostics && mvn -B -DskipTests package)", 2)
    port = _free_port()
    report_dir = tmp_path_factory.mktemp("vd-reports")
    log = open(tmp_path_factory.getbasetemp() / "vehicle-diagnostics.log", "w")
    proc = subprocess.Popen(
        ["java", "-jar", str(jars[0]), f"--server.port={port}", "--server.address=127.0.0.1"],
        env={**os.environ, "DIAGNOSTICS_REPORT_DIR": str(report_dir)},
        stdout=log, stderr=subprocess.STDOUT,
    )
    url = f"http://127.0.0.1:{port}"
    try:
        _wait_until_up(url + "/", proc)
        yield url
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=20)
        except subprocess.TimeoutExpired:
            proc.kill()
        log.close()


@pytest.fixture(scope="session")
def browser_type_launch_args(browser_type_launch_args):
    chrome = os.environ.get("PLAYWRIGHT_CHROME_PATH")
    return {**browser_type_launch_args, "executable_path": chrome} if chrome else browser_type_launch_args
