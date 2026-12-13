"""Audit compiled app method references against the supplied Android SDK API database.
No control-flow analysis: any post-minSdk platform reference requires review.
Usage: python3 tests/PlatformApiAudit.py CLASSES API_XML TRANSFORMS [MIN_SDK]
"""
import pathlib, struct, sys, xml.etree.ElementTree as ET, zipfile

def parse(data):
    pos = 8
    def u2():
        nonlocal pos
        n = struct.unpack_from('>H', data, pos)[0]; pos += 2
        return n
    count = u2(); cp = [None] * count; i = 1
    while i < count:
        tag = data[pos]; pos += 1
        if tag == 1:
            n = u2(); cp[i] = (tag, data[pos:pos+n].decode('utf8', errors='replace')); pos += n
        elif tag in (7, 8, 16, 19, 20): cp[i] = (tag, u2())
        elif tag in (9, 10, 11, 12, 17, 18): cp[i] = (tag, u2(), u2())
        elif tag in (3, 4): pos += 4
        elif tag in (5, 6): pos += 8; i += 1
        elif tag == 15: pos += 3
        else: raise ValueError(tag)
        i += 1
    def name(index): return cp[cp[index][1]][1]
    u2(); owner = name(u2()); parent = u2(); parents = [name(parent)] if parent else []
    parents += [name(u2()) for _ in range(u2())]
    refs = []
    for entry in cp:
        if entry and entry[0] in (10, 11):
            nt = cp[entry[2]]; refs.append((name(entry[1]), cp[nt[1]][1] + cp[nt[2]][1]))
    return owner, parents, refs

classes, xml, transforms = map(pathlib.Path, sys.argv[1:4]); minimum = int(sys.argv[4]) if len(sys.argv)>4 else 23
platform = {c.get('name'): c for c in ET.parse(xml).getroot().findall('class')}
hierarchy = {}; references = []
for file in classes.rglob('*.class'):
    owner, parents, refs = parse(file.read_bytes()); hierarchy[owner] = parents
    references += [(owner, target, method) for target, method in refs]
for jar in transforms.rglob('classes.jar'):
    with zipfile.ZipFile(jar) as archive:
        for name in archive.namelist():
            if name.endswith('.class'):
                owner, parents, _ = parse(archive.read(name)); hierarchy[owner] = parents

def introduced(owner, method, visited=None):
    visited = set() if visited is None else visited
    if owner in visited: return None
    visited.add(owner)
    node = platform.get(owner)
    if node is not None:
        for m in node.findall('method'):
            if m.get('name') == method: return int(m.get('since', node.get('since', '1')))
        parents = [p.get('name') for p in node if p.tag in ('extends', 'implements')]
    else: parents = hierarchy.get(owner, [])
    for parent in parents:
        result = introduced(parent, method, visited)
        if result is not None: return result
    return None

failures = set()
for origin, target, method in references:
    api = introduced(target, method)
    if api is not None and api > minimum: failures.add((origin, target, method, api))
for origin, target, method, api in sorted(failures): print(f'API {api}: {origin} -> {target}.{method}')
print(f'{len(references)} compiled method references; {len(failures)} above API {minimum}')
sys.exit(bool(failures))
