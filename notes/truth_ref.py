# Reference (Python) of the truth-table circuit maker, checked on every 2- and 3-input function before the Kotlin port.
import itertools, sys

def cubes(n):
    for mask in range(1 << n):
        sub = mask
        while True:
            yield (mask, sub)
            if sub == 0: break
            sub = (sub - 1) & mask

def covers(cube, r):
    mask, val = cube
    return (r & mask) == val

def minimize(n, ones):
    ones = set(ones)
    valid = [c for c in cubes(n) if all((r in ones) for r in range(1 << n) if covers(c, r)) and any(covers(c, r) for r in range(1 << n))]
    def contains(big, small):
        return (big[0] & small[0]) == big[0] and (small[1] & big[0]) == big[1] and big != small
    primes = [c for c in valid if not any(contains(o, c) for o in valid)]
    best = None
    for k in range(1, len(primes) + 1):
        for combo in itertools.combinations(primes, k):
            if all(any(covers(c, r) for c in combo) for r in ones):
                lits = sum(bin(c[0]).count("1") for c in combo)
                if best is None or lits < best[0]: best = (lits, combo)
        if best is not None: break
    return list(best[1]) if best else []

# parts: (id, kind, x, y, rot, first)
def build(n, ones):
    if not ones or len(ones) == (1 << n): return None
    terms = minimize(n, ones)
    parts = []
    def add(kind, x, y, rot=0, first=None):
        parts.append(dict(id=len(parts) + 1, kind=kind, x=x, y=y, rot=rot, first=first))
        return parts[-1]
    P, M = 1, 2
    def tag(x, y, net): add("tag", x, y, 0, float(net))
    add("bat", 2, 2, 1); tag(2, 2, P); tag(2, 4, M)
    var_net = {}; comp_net = {}
    for k in range(n):
        y = 2 + 4 * k
        add("sw", 6, y, 0); tag(6, y, P); tag(8, y, 10 + k); var_net[k] = 10 + k
    need = set()
    for mask, val in terms:
        for k in range(n):
            bit = 1 << (n - 1 - k)   # variable k = bit from the top (A is the top bit)
            if mask & bit and not (val & bit): need.add(k)
    for j, k in enumerate(sorted(need)):
        y = 2 + 4 * j
        add("not", 12, y, 0); tag(12, y, var_net[k]); tag(14, y, 20 + k); comp_net[k] = 20 + k
    nxt = [30]
    def new_net():
        nxt[0] += 1; return nxt[0] - 1
    and_row = [0]; or_row = [0]
    def gate2(kind, col, row, a, b):
        y = 2 + 4 * row[0]; row[0] += 1
        add(kind, col, y, 0); out = new_net()
        tag(col, y, a); tag(col, y + 2, b); tag(col + 3, y + 1, out)
        return out
    term_nets = []
    for mask, val in terms:
        lits = []
        for k in range(n):
            bit = 1 << (n - 1 - k)
            if mask & bit: lits.append(var_net[k] if (val & bit) else comp_net[k])
        net = lits[0]
        for l in lits[1:]: net = gate2("and", 18, and_row, net, l)
        term_nets.append(net)
    res = term_nets[0]
    for t in term_nets[1:]: res = gate2("or", 24, or_row, res, t)
    add("res", 28, 2, 0); tag(28, 2, res)
    add("led", 30, 2, 1); tag(30, 4, M)
    return terms, parts, res

def pins(p):
    k = p["kind"]; x, y, rot = p["x"], p["y"], p["rot"]
    if k == "tag": return [(x, y)]
    if k in ("and", "or"): return [(x, y), (x, y + 2), (x + 3, y + 1)]
    bx = x + {0: 2, 2: -2}.get(rot, 0); by = y + {1: 2, 3: -2}.get(rot, 0)
    return [(x, y), (bx, by)]

def simulate(parts, assign):
    parent = {}
    def find(a):
        parent.setdefault(a, a)
        while parent[a] != a:
            parent[a] = parent[parent[a]]; a = parent[a]
        return a
    def union(a, b): parent[find(a)] = find(b)
    tags = {}
    for p in parts:
        for q in pins(p): find(q)
        if p["kind"] == "tag":
            tags.setdefault(p["first"], []).append(p["x"], ) if False else tags.setdefault(p["first"], []).append((p["x"], p["y"]))
    for net, pts in tags.items():
        for q in pts[1:]: union(pts[0], q)
    plus = find(pins(parts[0])[0]); minus = find(pins(parts[0])[1])
    val = {}
    val[plus] = 1; val[minus] = 0
    sws = [p for p in parts if p["kind"] == "sw"]
    for i, p in enumerate(sws): val[find(pins(p)[1])] = assign[i]
    # the plus pin of a switch is the plus net (a tag joins it); open or closed the input node is 0/1 by the switch
    gates = [p for p in parts if p["kind"] in ("and", "or", "not")]
    for _ in range(50):
        ch = False
        for g in gates:
            ps = [find(q) for q in pins(g)]
            ins = [val.get(q, 0) for q in ps[:-1]]
            out = (ins[0] & ins[1]) if g["kind"] == "and" else (ins[0] | ins[1]) if g["kind"] == "or" else 1 - ins[0]
            if val.get(ps[-1]) != out: val[ps[-1]] = out; ch = True
        if not ch: break
    res = [p for p in parts if p["kind"] == "res"][0]
    return val.get(find(pins(res)[0]), 0)

def pin_clash(parts):
    seen = {}
    bad = []
    for p in parts:
        if p["kind"] == "tag": continue
        for q in pins(p):
            if q in seen and q != (30, 2): bad.append((q, p["id"], seen[q]))
            seen[q] = p["id"]
    return bad

fails = 0; count = 0; maxrows = 0
for n in (2, 3):
    for f in range(1, (1 << (1 << n)) - 1):
        ones = [r for r in range(1 << n) if (f >> r) & 1]
        out = build(n, ones)
        terms, parts, res = out
        if pin_clash(parts): print("clash", n, f, pin_clash(parts)); fails += 1
        maxrows = max(maxrows, max(max(q[1] for q in pins(p)) for p in parts))
        for r in range(1 << n):
            assign = [(r >> (n - 1 - k)) & 1 for k in range(n)]
            got = simulate(parts, assign)
            want = 1 if r in ones else 0
            count += 1
            if got != want: fails += 1; print("FAIL", n, f, r, got, want)
print("checked", count, "fails", fails, "max row", maxrows)
