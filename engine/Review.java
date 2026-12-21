import java.nio.file.*;
import java.util.*;
import org.apache.jena.geosparql.configuration.GeoSPARQLConfig;
import org.apache.jena.query.*;
import org.apache.jena.riot.*;
import org.apache.jena.update.UpdateAction;

public class Review {
 static Path out;
 static void run(Dataset d,String rq,String name)throws Exception{
   try(var q=QueryExecutionFactory.create(Files.readString(Path.of(rq)),d);
       var f=Files.newOutputStream(out.resolve(name+".json"))){
     ResultSetFormatter.outputAsJSON(f,q.execSelect());
   }
 }
 public static void main(String[] args)throws Exception{
  out=Path.of(args[0]);
  GeoSPARQLConfig.setupNoIndex(false);
  GeoSPARQLConfig.allowGeometrySRSTransformation(false);
  System.out.println("Jena "+org.apache.jena.Jena.VERSION+" / JTS "+org.locationtech.jts.JTSVersion.CURRENT_VERSION);
  for(String name:List.of("EXP3_1_Joint_Query","Type_Only","Before_Within","topology"))
    QueryFactory.create(Files.readString(Path.of("case",name+".rq")));
  for(String name:List.of("north","west","both"))
    org.apache.jena.update.UpdateFactory.create(Files.readString(Path.of("case","drop_"+name+".ru")));
  var ritual=DatasetFactory.create();
  RDFDataMgr.read(ritual,Path.of("ritual/2015.trig").toUri().toString());
  run(ritual,"ritual/roles.rq","roles");
  var demo=DatasetFactory.create();
  RDFDataMgr.read(demo.getDefaultModel(),Path.of("synthetic/synthetic.ttl").toUri().toString());
  try(var files=Files.list(Path.of("synthetic/queries"))){
   for(var file:files.filter(f->f.toString().endsWith(".rq")).sorted().toList())
     run(demo,file.toString(),file.getFileName().toString().replace(".rq",""));
  }
  run(demo,"synthetic/topology.rq","topology");
  UpdateAction.parseExecute(Files.readString(Path.of("synthetic/drop.ru")),demo);
  run(demo,"synthetic/queries/03_full.rq","after_full");
  run(demo,"synthetic/queries/02_type.rq","after_type");
  run(demo,"synthetic/claims.rq","claims");
 }
}
