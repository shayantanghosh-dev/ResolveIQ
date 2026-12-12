"""Query OSV for the packaged dependency snapshot; fail closed on network errors."""
import csv, json, pathlib, urllib.request, sys
root = pathlib.Path(__file__).resolve().parents[1]
rows = list(csv.DictReader((root/'docs/dependency-inventory.csv').open()))
queries = [{'package': {'ecosystem': r['ecosystem'], 'name': (r['group']+':' if r['ecosystem']=='Maven' else '')+r['artifact']}, 'version': r['version']} for r in rows]
try:
    req = urllib.request.Request('https://api.osv.dev/v1/querybatch', data=json.dumps({'queries': queries}).encode(), headers={'Content-Type':'application/json'})
    with urllib.request.urlopen(req, timeout=90) as response:
        results = json.load(response)['results']
    if len(results)!=len(rows): raise ValueError('Incomplete advisory response')
    report = [{'dependency':r, 'advisories':v.get('vulns',[])} for r,v in zip(rows,results)]
    (root/'osv-report.json').write_text(json.dumps(report,indent=2))
    hits = sum(bool(x['advisories']) for x in report)
    print(f'{len(rows)} queried; {hits} dependencies with matching advisories. See osv-report.json.')
    sys.exit(1 if hits else 0)
except Exception as e:
    print(f'Scan incomplete: {e}',file=sys.stderr)
    sys.exit(2)
