(() => {
  const $ = (id) => document.getElementById(id);
  const api = '/api/v1';

  function show(el, text, cls) {
    el.textContent = text;
    el.className = 'result' + (cls ? ' ' + cls : '');
  }

  async function errorText(res) {
    try {
      const body = await res.json();
      if (body && body.error) return body.error;
    } catch (e) { /* not JSON */ }
    return 'HTTP ' + res.status;
  }

  function cell(row, text) {
    const td = document.createElement('td');
    td.textContent = text == null ? '' : String(text);
    row.appendChild(td);
    return td;
  }

  $('report-file').addEventListener('change', async (e) => {
    const file = e.target.files[0];
    if (file) $('report-yaml').value = await file.text();
  });

  $('upload-btn').addEventListener('click', async () => {
    const out = $('upload-result');
    const yaml = $('report-yaml').value;
    if (!yaml.trim()) { show(out, 'Choose a file or paste a report first.', 'error'); return; }
    show(out, 'Uploading...');
    const res = await fetch(api + '/diagnostics/reports', {
      method: 'POST', headers: { 'Content-Type': 'application/x-yaml' }, body: yaml,
    });
    if (!res.ok) { show(out, 'Upload failed: ' + await errorText(res), 'error'); return; }
    const body = await res.json();
    show(out, 'Uploaded report ' + body.reportId + ' for VIN ' + body.vin, 'ok');
    $('vin').value = body.vin;
    await loadVehicle(body.vin);
  });

  $('vin-form').addEventListener('submit', (e) => {
    e.preventDefault();
    loadVehicle($('vin').value.trim());
  });

  async function loadVehicle(vin) {
    const err = $('view-error');
    show(err, '', 'error');
    $('health').hidden = true;
    $('reports').hidden = true;
    $('export-btn').disabled = true;
    $('download-link').hidden = true;
    show($('export-result'), '');
    if (!vin) { show(err, 'Enter a VIN.', 'error'); return; }
    const enc = encodeURIComponent(vin);
    const [healthRes, reportsRes] = await Promise.all([
      fetch(api + '/vehicles/' + enc + '/health'),
      fetch(api + '/vehicles/' + enc + '/diagnostics'),
    ]);
    if (healthRes.status === 404) { show(err, 'No reports for VIN ' + vin, 'error'); return; }
    if (!healthRes.ok) { show(err, 'Could not load health: ' + await errorText(healthRes), 'error'); return; }
    const health = await healthRes.json();
    const status = $('health-status');
    status.textContent = health.status;
    status.className = 'status-' + health.status;
    $('health-report').textContent = health.lastReportId;
    $('health-captured').textContent = health.lastCapturedAt;
    $('health-soh').textContent = health.batteryStateOfHealthPct + ' %';
    $('health-critical').textContent = health.activeCriticalCodes.length ? health.activeCriticalCodes.join(', ') : 'None';
    $('health').hidden = false;

    if (reportsRes.ok) {
      const tbody = $('reports-body');
      tbody.replaceChildren();
      for (const r of await reportsRes.json()) {
        const row = document.createElement('tr');
        cell(row, r.reportId);
        cell(row, r.capturedAt);
        cell(row, r.odometerKm);
        cell(row, r.softwareVersion);
        cell(row, r.battery ? r.battery.stateOfChargePct : '');
        cell(row, r.battery ? r.battery.stateOfHealthPct : '');
        const codes = cell(row, '');
        const dtcs = r.troubleCodes || [];
        if (dtcs.length === 0) {
          codes.textContent = 'None';
        } else {
          const ul = document.createElement('ul');
          ul.className = 'dtc';
          for (const d of dtcs) {
            const li = document.createElement('li');
            li.textContent = d.code + ' [' + d.severity + '] ' + d.ecu + ': ' + d.description;
            ul.appendChild(li);
          }
          codes.appendChild(ul);
        }
        tbody.appendChild(row);
      }
      $('reports').hidden = false;
    }
    $('export-btn').disabled = false;
  }

  $('export-btn').addEventListener('click', async () => {
    const out = $('export-result');
    const vin = $('vin').value.trim();
    show(out, 'Exporting...');
    const res = await fetch(api + '/vehicles/' + encodeURIComponent(vin) + '/diagnostics/export', { method: 'POST' });
    if (!res.ok) { show(out, 'Export failed: ' + await errorText(res), 'error'); return; }
    const { name } = await res.json();
    show(out, 'Exported ' + name, 'ok');
    const link = $('download-link');
    link.href = api + '/diagnostics/exports?name=' + encodeURIComponent(name);
    link.download = name;
    link.textContent = 'Download ' + name;
    link.hidden = false;
  });
})();
