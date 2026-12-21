from zipfile import ZipFile
from pathlib import Path

def prepare(tmp,sources,javac,call):
    if not __debug__:raise RuntimeError('Use Python without -O')
    with ZipFile(sources) as z:
        original = z.read('org/apache/jena/geosparql/implementation/SRSInfo.java').decode('utf-8')
    # Dispatch only two local engineering frames and supply their finite canvas bounds.
    mark = '        DirectPosition lowerCorner = crsDomain.getLowerCorner();'
    assert original.count(mark)==1
    insert = '''        // EXP-2.1: continuous local engineering CRS, domain from the registered axes.
        if (crsDomain == null && PageCRS.hasCanvas(crs)) {
            var x = crs.getCoordinateSystem().getAxis(0);
            var y = crs.getCoordinateSystem().getAxis(1);
            return new Envelope(x.getMinimumValue(), x.getMaximumValue(), y.getMinimumValue(), y.getMaximumValue());
        }
'''
    assert original.count('this.crs = CRS.forCode(srsURI);')==1
    modified = original.replace(mark,insert+mark).replace('this.crs = CRS.forCode(srsURI);','this.crs = PageCRS.resolve(srsURI);')
    java_source = tmp/'SRSInfo.java'
    java_source.write_text(modified,encoding='utf-8')
    call(javac+['engine/PageCRS.java','engine/RunGeo.java'])
    call(javac+[java_source])

def replay(graph,tmp,src,javac,jvm,out,call,rows,compare,check):
    prepare(tmp,src,javac,call)
    folder=Path(__file__).parent/'case'
    def query(rq,label,update=None):
        dest=out/(label+'.json')
        call(jvm+['RunGeo',graph,rq,dest]+([folder/update] if update else []))
        return rows(dest)
    for mutation,expected in [(None,'NW'),('north','W'),('west','N'),('both','')]:
        change='drop_'+mutation+'.ru' if mutation else None
        for q,ids in [('EXP3_1_Joint_Query',expected),('Type_Only','NW'),('Before_Within',expected)]:
            result=query(folder/(q+'.rq'),q+'_'+str(mutation),change)
            check(sorted(v['element'].split(':')[-1] for v in result)==['PL15-Lane'+x for x in ids],(mutation,q))
    # Only expose WKT to the local comparison process. Never write it to the release.
    text=(folder/'topology.rq').read_text(encoding='utf8').replace('SELECT ?sheet','SELECT ?wa ?wb ?sheet')
    rq=tmp/'local.rq'
    rq.write_text(text,encoding='utf8')
    record=tmp/'predicates.json'
    call(jvm+['RunGeo',graph,rq,record])
    check(compare(rows(record),21)==[7,7,14,7,0],'case totals')
