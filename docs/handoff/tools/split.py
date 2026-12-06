import re,os,sys,collections
def load(root):
    files={}
    for d,_,fs in os.walk(root+'/src/main/java'):
        for f in fs:
            if f.endswith('.java'):
                p=os.path.join(d,f); s=open(p,errors='ignore').read()
                pk=re.search(r'^package\s+([\w.]+);',s,re.M)
                files[p]=(pk.group(1) if pk else '',s)
    return files
PLAT=re.compile(r'^import\s+(static\s+)?(net\.fabricmc\.(?!fabric\.api\.transfer\.v1)|net\.neoforged|team\.reborn|eu\.pb4|dev\.emi|mezz\.jei|org\.spongepowered)',re.M)
def analyse(root,ext_ok=()):
    F=load(root)
    byname={}
    for p,(pk,s) in F.items():
        byname[pk+'.'+os.path.basename(p)[:-5]]=p
    pkgcls=collections.defaultdict(list)
    for fq in byname: pkgcls[fq.rsplit('.',1)[0]].append(fq)
    deps={}
    for p,(pk,s) in F.items():
        d=set()
        for m in re.finditer(r'^import\s+(?:static\s+)?([\w.]+?)(?:\.\*)?;',s,re.M):
            fq=m.group(1)
            while fq and fq not in byname and '.' in fq: fq=fq.rsplit('.',1)[0]
            if fq in byname: d.add(byname[fq])
        body=re.sub(r'^import .*$','',s,flags=re.M)
        words=set(re.findall(r'\b[A-Z]\w+\b',body))
        for fq in pkgcls[pk]:
            if fq.rsplit('.',1)[1] in words and byname[fq]!=p: d.add(byname[fq])
        deps[p]=d
    plat={p for p,(pk,s) in F.items() if PLAT.search(s) or 'mixin' in pk.split('.') or p.endswith('Fabric.java') or 'FabricClient' in p}
    common=set(F)-plat
    changed=True
    while changed:
        changed=False
        for p in list(common):
            if deps[p]-common:
                common.discard(p); changed=True
    return F,common,plat,deps
for root in sys.argv[1:]:
    F,common,plat,deps=analyse(root)
    print(root.split('/')[-1],'total',len(F),'-> common',len(common),'fabric',len(F)-len(common),' (direct platform files:',len(plat),')')
    # which direct-plat categories
    cat=collections.Counter()
    for p in plat:
        s=F[p][1]
        for m in re.finditer(r'^import\s+(?:static\s+)?(net\.fabricmc\.[\w.]+?)\.[A-Z]',s,re.M):
            cat[re.sub(r'\.v\d+.*','',m.group(1))]+=1
    print(cat.most_common(12))
