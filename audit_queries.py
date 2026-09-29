import os
import re

files = []
for root, _, fs in os.walk("backend"):
    for f in fs:
        if f.endswith(".php"):
            files.append(os.path.join(root, f))

print(f"Auditing {len(files)} PHP files...")

# Let's inspect all prepare and query calls
concatenated_queries = []
mismatched_params = []

for fp in files:
    with open(fp, "r", encoding="utf-8") as fh:
        content = fh.read()
    
    # Check for direct variable concatenation inside prepare or query
    # e.g., prepare("SELECT ... " . $var) or query(" ... $var ... ")
    # Safe: $query with .= " ..." where each piece has named placeholders
    direct_concat = re.findall(r'\$pdo->(query|prepare)\s*\(\s*["\'].*?\$.*?["\']\s*\)', content)
    if direct_concat:
        concatenated_queries.append((fp, direct_concat))

    # Also check if raw query() is used anywhere with variables
    raw_queries = re.findall(r'\$pdo->query\s*\((.*?)\)', content)
    for rq in raw_queries:
        if '$' in rq:
            concatenated_queries.append((fp, rq))

print(f"Unsafe raw query/prepare concatenations: {len(concatenated_queries)}")
for item in concatenated_queries:
    print("  ", item)
