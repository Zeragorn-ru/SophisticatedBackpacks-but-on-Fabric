import json,glob,sys
def conv(c):
    t=c.get('type')
    if t=='neoforge:or':
        return {'condition':'fabric:or','values':[conv(v) for v in c['values']]}
    if t=='neoforge:mod_loaded':
        return {'condition':'fabric:all_mods_loaded','values':[c['modid']]}
    n={'condition':t}; n.update({k:v for k,v in c.items() if k!='type'}); return n
def walk(o):
    ch=False
    if isinstance(o,dict):
        if 'neoforge:conditions' in o:
            o['fabric:load_conditions']=[conv(c) for c in o.pop('neoforge:conditions')]; ch=True
        for v in list(o.values()): ch|=walk(v)
    elif isinstance(o,list):
        for v in o: ch|=walk(v)
    return ch
n=0
for repo in sys.argv[1:]:
    for f in glob.glob(repo+'/src/generated/resources/**/*.json',recursive=True):
        try: d=json.load(open(f))
        except Exception: continue
        if walk(d):
            json.dump(d,open(f,'w'),indent=2); open(f,'a').write('\n'); n+=1
print('files converted',n)
