# Compare two jars entry by entry; class files that differ are compared by javap bytecode (no line tables).
import re, sys, zipfile, hashlib, subprocess, tempfile, os
JAVAP = '/home/davisr/.jdks/jdk-21.0.12.1+1/bin/javap'
a, b = zipfile.ZipFile(sys.argv[1]), zipfile.ZipFile(sys.argv[2])
na, nb = set(a.namelist()), set(b.namelist())
only_a, only_b = sorted(na - nb), sorted(nb - na)
diff, codediff = [], []
tmp = tempfile.mkdtemp()
def javap_all(z, names, side):
    # One javap run per side over every class that differs; output split per class.
    d = os.path.join(tmp, side); paths = []
    for i, n in enumerate(names):
        p = os.path.join(d, f'{i}.class'); os.makedirs(d, exist_ok=True); open(p, 'wb').write(z.read(n)); paths.append(p)
    res = {}
    for k in range(0, len(paths), 200):
        out = subprocess.run([JAVAP, '-c', '-p', '-constants'] + paths[k:k+200], capture_output=True, text=True).stdout
        parts = re.split(r'^Compiled from .*$', out, flags=re.M)[1:]
        for n, part in zip(names[k:k+200], parts): res[n] = part
    return res
for n in sorted(na & nb):
    if a.read(n) != b.read(n): diff.append(n)
cls = [n for n in diff if n.endswith('.class')]
ja, jb = javap_all(a, cls, 'a'), javap_all(b, cls, 'b')
codediff = [n for n in cls if ja.get(n) != jb.get(n)]
print(f"entries {len(na)} vs {len(nb)}; only in A {len(only_a)}, only in B {len(only_b)}; bytes differ {len(diff)}; bytecode differs {len(codediff)}")
for label, items in (('only A', only_a), ('only B', only_b), ('non-class differ', [d for d in diff if not d.endswith('.class')]), ('bytecode differs', codediff)):
    for i in items[:40]: print(f"  {label}: {i}")
