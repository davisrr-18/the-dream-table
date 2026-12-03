# Merge three versions of a source file into one Stonecutter file, active = 1.21.1 (B).
# A = 1.20.1, B = 1.21.1, C = 1.21.11. Usage: scmerge.py A B C OUT  (a missing file is passed as "-")
# Self-check: evaluating the output for each version gives back that version's file exactly.
import sys, subprocess, re, tempfile, os

def read(p):
    if p == '-': return None
    with open(p, encoding='utf8') as f: t = f.read()
    return t

def lines(t):
    return [] if t is None else t.split('\n')

def hunks(base, other):
    """git histogram diff hunks as (bs, be, os, oe) 0-based half-open over base/other line lists."""
    with tempfile.TemporaryDirectory() as d:
        pa, pb = os.path.join(d, 'a'), os.path.join(d, 'b')
        open(pa, 'w', encoding='utf8').write('\n'.join(base) + '\n')
        open(pb, 'w', encoding='utf8').write('\n'.join(other) + '\n')
        out = subprocess.run(['git', 'diff', '--no-index', '--histogram', '-U0', '--no-color', pa, pb],
                             capture_output=True, text=True).stdout
    res = []
    for m in re.finditer(r'^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@', out, re.M):
        b1, bl, o1, ol = int(m[1]), int(m[2] or 1), int(m[3]), int(m[4] or 1)
        bs = b1 if bl == 0 else b1 - 1
        os_ = o1 if ol == 0 else o1 - 1
        res.append((bs, bs + bl, os_, os_ + ol))
    return res

COND = {'A': '<1.21', 'B': '1.21.1', 'C': '>=1.21.11'}

def escape(l):
    return l.replace('/*', '/^').replace('*/', '^/')

def indent_of(*segs):
    for seg in segs:
        for l in seg:
            if l.strip(): return l[:len(l) - len(l.lstrip())]
    return ''

def emit_block(branches, ind):
    """branches: list of (condition or None for else, lines, active)."""
    out = []
    prev_inactive = False
    for i, (cond, seg, active) in enumerate(branches):
        head = ('if ' + cond + ' {') if i == 0 else ('} else {' if cond is None else '} elif ' + cond + ' {')
        out.append(ind + ('*/' if prev_inactive else '') + '//? ' + head if i == 0 else ind + ('*/' if prev_inactive else '') + '//?' + head)
        if active or not seg:
            out.extend(seg)
            prev_inactive = False
        else:
            esc = [escape(l) for l in seg]
            k = next((i for i, l in enumerate(esc) if l.strip()), 0)  # Stonecutter opens on the first non-blank line
            f = esc[k]
            lead = f[:len(f) - len(f.lstrip())]
            esc[k] = lead + '/*' + f[len(lead):]
            out.extend(esc)
            prev_inactive = True
    out.append(ind + ('*/' if prev_inactive else '') + '//?}')
    return out

def region_block(a, b, c, has):
    ind = indent_of(b, a, c)
    present = [v for v in 'ABC' if has[v]]
    seg = {'A': a, 'B': b, 'C': c}
    groups = []  # list of (versions, lines)
    for v in present:
        for g in groups:
            if g[1] == seg[v]:
                g[0].append(v); break
        else:
            groups.append([[v], seg[v]])
    if len(groups) == 1:
        return list(groups[0][1])
    def cond(vs):
        vs = set(vs)
        if vs == {'A', 'B'}: return '<1.21.11'
        if vs == {'B', 'C'}: return '>=1.21'
        if vs == {'A', 'C'}: return '!=1.21.1'
        if len(vs) == 1: return COND[vs.pop()]
        raise ValueError(vs)
    # Order: groups by earliest version; the last one becomes "else" when it covers the remaining versions.
    groups.sort(key=lambda g: min('ABC'.index(v) for v in g[0]))
    branches = []
    for i, (vs, l) in enumerate(groups):
        last = i == len(groups) - 1
        branches.append((None if last else cond(vs), l, 'B' in vs))
    # An "else" must not catch a version that has no file at all; versions without the file never evaluate it.
    return emit_block(branches, ind)

def comment_state(ls):
    """For each line index (and len), whether that line starts inside a /* */ comment."""
    res, inb = [], False
    for l in ls:
        res.append(inb)
        i, n, q = 0, len(l), None
        while i < n:
            ch = l[i]
            if inb:
                if l.startswith('*/', i): inb = False; i += 2; continue
            elif q:
                if ch == '\\': i += 2; continue
                if ch == q: q = None
            elif ch in '"\'': q = ch
            elif l.startswith('//', i): break
            elif l.startswith('/*', i): inb = True; i += 2; continue
            i += 1
    res.append(inb)
    return res

def merge(ta, tb, tc):
    has = {'A': ta is not None, 'B': tb is not None, 'C': tc is not None}
    A, B, C = lines(ta), lines(tb), lines(tc)
    if not has['B']:
        # File absent in 1.21.1: base it on whichever exists, the absent active version gets no code.
        raise ValueError('B must be given (pass an empty file when 1.21.1 has none)')
    ha = hunks(B, A) if has['A'] else []
    hc = hunks(B, C) if has['C'] else []
    evs = sorted([(h[0], h[1], 'A', h) for h in ha] + [(h[0], h[1], 'C', h) for h in hc])
    regions = []
    incomment = comment_state(B)
    src = {'A': A, 'C': C}
    for s, e, who, h in evs:
        # Markers cannot sit inside a /* */ comment: widen the region to the whole comment.
        # A commented-out block must not start with '?' either: "/*?" would read as a Stonecutter statement.
        first_other = src[who][h[2]] if h[2] < h[3] else ''
        while s > 0 and (incomment[s] or B[s].lstrip().startswith('?')
                         or (s == h[0] and first_other.lstrip().startswith('?'))):
            s -= 1
        while e < len(B) and incomment[e]: e += 1
        if regions and s <= regions[-1][1] and regions[-1][0] <= e:
            r = regions[-1]; r[0] = min(r[0], s); r[1] = max(r[1], e); r[2].append((who, h))
        else:
            regions.append([s, e, [(who, h)]])
    def seg_for(who, s, e, hs, src):
        # Base lines [s,e) with this version's hunks inside applied.
        own = sorted([h for w, h in hs if w == who])
        out, pos = [], s
        for bs, be, os_, oe in own:
            out.extend(B[pos:bs]); out.extend(src[os_:oe]); pos = be
        out.extend(B[pos:e])
        return out
    def wrapped(seg):
        body = [l.strip() for l in seg if l.strip()]
        return bool(body) and ((body[0].startswith('/*') and body[-1].endswith('*/'))
                               or all(l.startswith('//') for l in body))
    # Stonecutter takes a branch whose whole content is one /* */ comment for commented-out code:
    # extend such a region down to the next line of code.
    i = 0
    while i < len(regions):
        s, e, hs = regions[i]
        while e < len(B) and any(wrapped(x) for x in (
                B[s:e], seg_for('A', s, e, hs, A) if has['A'] else [], seg_for('C', s, e, hs, C) if has['C'] else [])):
            e += 1
            while e < len(B) and incomment[e]: e += 1
            if i + 1 < len(regions) and regions[i + 1][0] <= e:
                nxt = regions.pop(i + 1); e = max(e, nxt[1]); hs = hs + nxt[2]
        regions[i] = [s, e, hs]; i += 1
    out, pos = [], 0
    for s, e, hs in regions:
        out.extend(B[pos:s])
        a = seg_for('A', s, e, hs, A) if has['A'] else None
        c = seg_for('C', s, e, hs, C) if has['C'] else None
        out.extend(region_block(a if a is not None else [], B[s:e], c if c is not None else [], has))
        pos = e
    out.extend(B[pos:])
    return '\n'.join(out)

# --- evaluator used for the self-check (mirrors Stonecutter for the subset this tool writes) ---
VER = {'A': (1, 20, 1), 'B': (1, 21, 1), 'C': (1, 21, 11)}
def test(cond, v):
    x = VER[v]
    m = re.fullmatch(r'(<|>=|!=|=)?(\d+(?:\.\d+)*)', cond)
    op, ver = m[1] or '=', tuple(int(p) for p in m[2].split('.'))
    ver = ver + (0,) * (3 - len(ver))
    return {'<': x < ver, '>=': x >= ver, '!=': x != ver, '=': x == ver}[op]

def unescape(l):
    return l.replace('/^', '/*').replace('^/', '*/')

def evaluate_exact(text, v):
    """A branch is commented out exactly when the marker that closes it starts with */ (as Stonecutter writes it)."""
    res, buf = [], None
    on = taken = False
    def flush(wrapped):
        if not buf: return
        seg = list(buf)
        if wrapped:
            k = next((i for i, l in enumerate(seg) if l.strip()), 0)
            f = seg[k]; lead = f[:len(f) - len(f.lstrip())]
            assert f[len(lead):].startswith('/*'), f
            seg[k] = lead + f[len(lead) + 2:]
            seg = [unescape(l) for l in seg]
        if on: res.extend(seg)
    for l in text.split('\n'):
        s = l.strip()
        mk = re.fullmatch(r'(\*/)?//\?\s*(?:if (.+) \{|\} elif (.+) \{|(\} else \{)|(\}))', s)
        if not mk:
            (res if buf is None else buf).append(l); continue
        wrapped = mk[1] is not None
        if mk[2] is not None:
            taken = on = test(mk[2], v); buf = []; continue
        flush(wrapped)
        if mk[3] is not None:
            on = (not taken) and test(mk[3], v); taken |= on; buf = []
        elif mk[4] is not None:
            on = not taken; taken = True; buf = []
        else:
            buf = None
    return '\n'.join(res)

if __name__ == '__main__':
    pa, pb, pc, po = sys.argv[1:5]
    ta, tb, tc = read(pa), read(pb), read(pc)
    m = merge(ta, tb, tc)
    for v, t in (('A', ta), ('B', tb), ('C', tc)):
        if t is not None and evaluate_exact(m, v) != t:
            sys.exit(f'SELF-CHECK FAILED for {v}: {pb}')
    open(po, 'w', encoding='utf8').write(m)
