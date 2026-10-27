import glob
import re

sql_files = glob.glob('backend/sql/*.sql')
for sf in sorted(sql_files):
    print('='*70)
    print(f'FILE: {sf}')
    print('='*70)
    with open(sf, 'r', encoding='utf-8') as f:
        content = f.read()
    lines = content.splitlines()
    print(f'Total lines: {len(lines)}, Total characters: {len(content)}')
    tables = re.findall(r'CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?`?([a-zA-Z0-9_]+)`?', content, re.IGNORECASE)
    alters = re.findall(r'ALTER\s+TABLE\s+`?([a-zA-Z0-9_]+)`?', content, re.IGNORECASE)
    inserts = re.findall(r'INSERT\s+INTO\s+`?([a-zA-Z0-9_]+)`?', content, re.IGNORECASE)
    print(f'Tables created ({len(tables)}): {tables}')
    print(f'Tables altered ({len(alters)}): {alters}')
    print(f'Tables inserted ({len(inserts)}): {set(inserts)}')
