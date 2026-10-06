import glob
import re
import os
import json

def parse_php_endpoint(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        src = f.read()

    # Determine allowed HTTP methods
    methods = []
    if "REQUEST_METHOD" in src:
        has_get_check = "=== 'GET'" in src or '=== "GET"' in src or "!== 'GET'" in src or '!= "GET"' in src
        has_post_check = "=== 'POST'" in src or '=== "POST"' in src or "!== 'POST'" in src or '!= "POST"' in src
        if has_get_check and has_post_check:
            methods = ['GET', 'POST']
        elif "!== 'GET'" in src or '!= "GET"' in src or "=== 'GET'" in src or '=== "GET"' in src:
            methods = ['GET']
        elif "!== 'POST'" in src or '!= "POST"' in src or "=== 'POST'" in src or '=== "POST"' in src:
            methods = ['POST']
    if not methods:
        methods = ['ANY']

    # Determine Auth requirement
    auth = 'PUBLIC'
    if 'RoleMiddleware::requireAdmin()' in src:
        auth = 'ADMIN'
    elif 'RoleMiddleware::requireStudent()' in src:
        auth = 'STUDENT'
    elif 'AuthMiddleware::authenticate()' in src:
        auth = 'AUTHENTICATED'

    get_params = re.findall(r'\$_GET\[[\'"](\w+)[\'"]\]', src)
    post_params = re.findall(r'\$_POST\[[\'"](\w+)[\'"]\]', src)
    json_keys = re.findall(r'\$input\[[\'"](\w+)[\'"]\]', src)
    validator_reqs = re.findall(r'Validator::requireFields\(\$input,\s*\[(.*?)\]\)', src)
    required_keys = []
    if validator_reqs:
        for r in validator_reqs:
            required_keys.extend(re.findall(r'[\'"](\w+)[\'"]', r))

    # Error codes
    error_codes = re.findall(r'Response::error\([^,]+,\s*[\'"]([A-Z0-9_]+)[\'"]', src)

    # Success data fields
    success_matches = re.findall(r'Response::success\([^,]*,\s*(\[.*?\])\s*(?:,\s*\d+)?\);', src, re.DOTALL)
    data_keys = []
    for sm in success_matches:
        keys = re.findall(r'[\'"](\w+)[\'"]\s*=>', sm)
        data_keys.extend(keys)

    return {
        'methods': methods,
        'auth': auth,
        'get_params': sorted(list(set(get_params))),
        'json_params': sorted(list(set(json_keys + post_params))),
        'required_params': sorted(list(set(required_keys))),
        'error_codes': sorted(list(set(error_codes))),
        'data_keys': sorted(list(set(data_keys)))
    }

with open('./app/src/main/java/com/quizora/app/api/ApiEndpoints.java') as f:
    api_src = f.read()

method_blocks = re.findall(r'@(GET|POST)\([\"\'](.*?)[\"\']\)\s+Call<([^;]+?)>\s+(\w+)\((.*?)\);', api_src, re.DOTALL)

android_endpoints = {}
for http_m, url, ret_type, fn_name, params in method_blocks:
    ret_type = re.sub(r'\s+', ' ', ret_type).strip()
    clean_params = []
    for p in params.split(','):
        p = p.strip()
        if p:
            clean_params.append(re.sub(r'\s+', ' ', p))
    android_endpoints[url] = {
        'method': http_m,
        'return_type': ret_type,
        'function_name': fn_name,
        'params': clean_params
    }

print(f'Parsed {len(android_endpoints)} Android endpoints in ApiEndpoints.java')

backend_files = sorted(glob.glob('./backend/api/**/*.php', recursive=True))
print(f'Found {len(backend_files)} PHP backend endpoints.')

missing = []
mismatches = []
ok_list = []

for bf in backend_files:
    url = os.path.relpath(bf, './backend').replace('\\', '/')
    php_info = parse_php_endpoint(bf)
    an_info = android_endpoints.get(url)

    if not an_info:
        missing.append((url, php_info))
        continue

    if an_info['method'] not in php_info['methods']:
        mismatches.append((url, an_info['method'], php_info['methods']))
    else:
        ok_list.append((url, an_info, php_info))

print(f'\n--- MISSING IN ANDROID ({len(missing)}) ---')
for url, p in missing:
    print(f'{url}: Methods={p["methods"]}, Auth={p["auth"]}, Inputs={p["required_params"] + p["get_params"]}')

print(f'\n--- METHOD MISMATCHES ({len(mismatches)}) ---')
for url, am, pm in mismatches:
    print(f'{url}: Android @{am} vs PHP {pm}')

print(f'\n--- MATCHED ENDPOINTS ({len(ok_list)}) ---')
for url, an, pn in ok_list:
    print(f'OK: {url} [{an["method"]}] -> {an["function_name"]}({", ".join(an["params"])}) -> Call<{an["return_type"]}>')
