import re,subprocess,sys,collections
jar='/root/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/26.2/minecraft-merged-deobf-26.2.jar'
src=sys.argv[1]
cache={}
def jp(cls):
    if cls not in cache:
        cache[cls]=subprocess.run(['javap','-p','-s','-cp',jar,cls],capture_output=True,text=True).stdout
    return cache[cls]
out=['classTweaker v1 official']
for line in open(src):
    line=line.strip()
    if not line or line.startswith('#'): continue
    p=line.split()
    mod,cls=p[0],p[1].replace('/','.')
    if 'neoforged' in cls: out.append('# SKIPPED (neoforge): '+line); continue
    base=mod.split('-')[0]; final_removed=mod.endswith('-f')
    kind='accessible' if base in('public','protected') else 'accessible'
    ext= base=='protected'
    icls=cls.replace('.','/')
    if len(p)==2:
        out.append(f'accessible class {icls}')
        continue
    name=p[2]
    if '(' in name or len(p)>3:
        # method: name+desc maybe joined
        m=re.match(r'([^\(]+)(\(.*)',name) if '(' in name else None
        if m: mn,desc=m.group(1),m.group(2)
        else: mn,desc=name,p[3]
        out.append(f'accessible method {icls} {mn} {desc}')
        if ext: out.append(f'extendable method {icls} {mn} {desc}')
    else:
        txt=jp(cls)
        mm=re.search(r'\b'+re.escape(name)+r';\n\s+descriptor: (\S+)',txt)
        if not mm: out.append(f'# FIELD NOT FOUND: {line}'); continue
        d=mm.group(1)
        out.append(f'accessible field {icls} {name} {d}')
        if final_removed or mod.endswith('-f'): out.append(f'mutable field {icls} {name} {d}')
print('\n'.join(out))
