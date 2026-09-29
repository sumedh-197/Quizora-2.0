import os
import re

files = []
for root, _, fs in os.walk("backend"):
    for f in fs:
        if f.endswith(".php"):
            files.append(os.path.join(root, f))

print(f"Total PHP files found: {len(files)}")

# 1. Check duplicate placeholders in queries
duplicate_placeholders = []
for fp in files:
    with open(fp, "r", encoding="utf-8") as fh:
        content = fh.read()
    
    # Match prepare calls with strings
    matches = re.finditer(r'prepare\s*\(\s*(["\'])(.*?)\1\s*\)', content, re.DOTALL)
    for m in matches:
        query_str = m.group(2)
        placeholders = re.findall(r':[a-zA-Z0-9_]+', query_str)
        seen = set()
        dups = set()
        for p in placeholders:
            if p in seen:
                dups.add(p)
            else:
                seen.add(p)
        if dups:
            snippet = " ".join(query_str.split())[:80]
            duplicate_placeholders.append((fp, list(dups), snippet))

print(f"\nQueries with duplicate named placeholders: {len(duplicate_placeholders)}")
for fp, dups, snippet in duplicate_placeholders:
    print(f"  {fp}: {dups} -> \"{snippet}...\"")
