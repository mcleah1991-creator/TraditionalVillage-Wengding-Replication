"""Run with Python 3.10+, Shapely 2.1+ and a JDK 21. Source graphs stay read-only."""
import json, sys, tempfile, hashlib, subprocess, os, shutil, argparse, urllib.request, csv
from pathlib import Path
import shapely
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parent
def load(p):return json.loads(p.read_bytes())
def check(ok,msg):
    if not ok:raise RuntimeError(msg)
def call(cmd):subprocess.run(list(map(str,cmd)),cwd=ROOT,check=True)
def names(rows):return sorted(r['element'].rsplit('/',1)[1] for r in rows)
def rows(p):
    return [{k:x['value'] for k,x in row.items()} for row in load(p)['results']['bindings']]
def compare(data,expected):
    check(len(data)==expected and len({(r['a'],r['b']) for r in data})==expected,'pair count')
    total=[0]*5
    for row in data:
        sa,a=row['wa'].split('>',1);sb,b=row['wb'].split('>',1)
        check(sa==sb and sa.startswith('<'),'CRS mismatch')
        a,b=map(shapely.from_wkt,[a.strip(),b.strip()])
        results=[a.within(b),b.contains(a),a.disjoint(b),a.intersects(b),a.touches(b)]
        for i,key in enumerate(['withinAB','containsBA','disjointAB','intersectsAB','touchesAB']):
            check(row[key]==str(results[i]).lower(),str((row['a'],row['b'],key)))
            total[i]+=int(results[i])
    print('Shapely',shapely.__version__,'GEOS',shapely.geos_version_string,expected*5,'matched. True by predicate:',total)
    return total
def main():
    arg=argparse.ArgumentParser()
    arg.add_argument('--repo',type=Path,default=Path.home()/'.m2/repository')
    arg.add_argument('--fetch',action='store_true')
    arg.add_argument('--out',type=Path,default=Path('results'))
    arg.add_argument('--case',type=Path,help='Optional authorized local EXP3_1_Input.ttl. Do not publish its outputs.')
    opt=arg.parse_args()
    output=opt.out.resolve();output.mkdir(parents=True,exist_ok=False)
    java=lambda s:Path(os.environ['JAVA_HOME'])/'bin'/s if os.getenv('JAVA_HOME') else s
    tree=ET.parse(next((ROOT/'ontology').glob('*.owx')))
    ns='{http://www.w3.org/2002/07/owl#}'
    root=tree.getroot()
    check(root.attrib['versionIRI'].endswith('/1.4.2-candidate'),'ontology version')
    import re
    prefix=root.attrib['ontologyIRI']+'/'
    local={el[0].attrib['IRI'][len(prefix):]:el[0].tag.split('}')[-1] for el in root.findall(ns+'Declaration') if el[0].attrib.get('IRI','').startswith(prefix)}
    counts=[list(local.values()).count(k) for k in ['Class','ObjectProperty','DataProperty']]
    check(counts==[104,50,1],counts)
    terms=set()
    for name in ['ritual/2015.trig','synthetic/synthetic.ttl','case/EXP3_1_Joint_Query.rq']:
        terms.update(re.findall(r'tv:(\w+)',(ROOT/name).read_text(encoding='utf8')))
    check(not terms.difference(local),terms.difference(local))
    print('Local declarations',counts,'Matched terms',len(terms))
    print('Ontology',root.attrib['versionIRI'],'(XML inspection only)')
    with tempfile.TemporaryDirectory() as folder:
        tmp=Path(folder);lib=tmp/'lib';lib.mkdir()
        for i,(name,digest) in enumerate(load(ROOT/'engine/jars.json').items()):
            source=name.endswith('-sources.jar')
            if source and not opt.case:continue
            check(name.endswith('.jar') and '..' not in name and not name.startswith('/'),'unsafe path')
            file=opt.repo.resolve()/name
            if not file.exists() and opt.fetch:
                with urllib.request.urlopen('https://repo.maven.apache.org/maven2/'+name,timeout=90) as stream:raw=stream.read()
                check(hashlib.sha256(raw).hexdigest()==digest,name)
                file.parent.mkdir(parents=True,exist_ok=True);file.write_bytes(raw)
            check(file.exists() and hashlib.sha256(file.read_bytes()).hexdigest()==digest,'Missing or mismatched jar '+name+' (use --fetch for missing jars)')
            if source:src=file
            else:shutil.copyfile(file,lib/f'{i:03}.jar')
        cp=str(tmp)+os.pathsep+str(lib/'*')
        javac=[java('javac'),'-encoding','UTF-8','-proc:none','-cp',cp,'-d',tmp]
        jvm=[java('java'),'-Dfile.encoding=UTF-8','-cp',cp]
        call(javac+['engine/Review.java']);call(jvm+['Review',output])
        result=lambda k:rows(output/(k+'.json'))
        roles=result('roles')
        check(sorted((r['event'].split(':')[-1],r['role'],r['claim'].split(':')[-1]) for r in roles)==[('collect','venue','F03'),('protect','venue','F10'),('return','destination','F09'),('weave','venue','F02')],'role mismatch')
        r=next(r for r in roles if r['role']=='destination')
        check(r['origin'].endswith(':grove') and r['originClaim'].endswith(':F08') and r['time']=='19:45','return')
        print('2015: 3 venues, 1 destination. Return from grove at 19:45.')
        for query,target in load(ROOT/'synthetic/expected.json').items():
            got=[]
            for row in result(query):
                v=dict(path=row['element'].split('/')[-1],area=row['core'].split('/')[-1])
                if query=='05_frames':v['sameFrame']=json.loads(row['sameFrame'])
                elif query!='01_before':v['within']=json.loads(row['GeoSPARQL_Result'])
                got.append(v)
            sort=lambda vals:sorted(json.dumps(x,sort_keys=True) for x in vals)
            check(sort(got)==sort(target),query)
            print(query,'PASS',len(got))
        check(not result('after_full') and names(result('after_type'))==['A','C'] and len(result('claims'))==2,'ablation')
        print('Synthetic ablation: 0 joint matches, A/C by type and containment, 2 statement records retained')
        check(compare(result('topology'),3)==[2,2,1,2,0],'synthetic totals')
        if opt.case:
            from restricted import replay
            replay(opt.case.resolve(),tmp,src,javac,jvm,output,call,rows,compare,check)
    print('PASS')
if __name__=='__main__':main()
