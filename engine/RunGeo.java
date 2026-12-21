import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.apache.jena.geosparql.configuration.GeoSPARQLConfig;
import org.apache.jena.geosparql.implementation.PageCRS;
import org.apache.jena.geosparql.implementation.registry.SRSRegistry;
import org.apache.jena.geosparql.implementation.registry.UnitsRegistry;
import org.apache.jena.query.*;
import org.apache.jena.riot.*;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.sparql.function.FunctionRegistry;
import org.apache.sis.referencing.CRS;
import org.apache.sis.measure.Units;
import org.opengis.referencing.cs.AxisDirection;

public class RunGeo {
    public static void main(String[] args) throws Exception {
        GeoSPARQLConfig.setupNoIndex(false);
        GeoSPARQLConfig.allowGeometrySRSTransformation(false);
        System.out.println("runtime=" + Runtime.version() + " Jena=" + org.apache.jena.Jena.VERSION);
        UnitsRegistry.addUnit("urn:wd:exp21:unit:pixel",Units.PIXEL);
        if (args.length==0) {
            String demo="urn:uuid:6baa1592-1d58-5c84-bf8c-34c51c423ac7";
            System.out.println("Stock local recognised="+SRSRegistry.getSRSInfo(demo).isSRSRecognised());
            String display="urn:ogc:def:crs:OGC:1.3:CRS1";
            System.out.println(display+" SIS_domain="+CRS.getDomainOfValidity(CRS.forCode(display)));
            SRSRegistry.getSRSInfo(display);
            return;
        }
        for (String srs : new TreeSet<>(PageCRS.NAMES.keySet())) {
            var info = SRSRegistry.getSRSInfo(srs);
            var crs = info.getCrs();
            var axes = crs.getCoordinateSystem();
            var bounds = info.getDomainEnvelope();
            if (bounds.getWidth()!=axes.getAxis(0).getMaximumValue() || bounds.getHeight()!=axes.getAxis(1).getMaximumValue())
                throw new IllegalStateException("Canvas bounds mismatch");
            System.out.println(srs+" name="+crs.getName()+" origin="+((org.opengis.referencing.crs.EngineeringCRS)crs).getDatum().getName()
                +" "+axes.getAxis(0).getDirection()+" "+axes.getAxis(1).getDirection()+" "+axes.getAxis(0).getUnit());
            System.out.println("recognised="+info.isSRSRecognised()+" XY="+info.isAxisXY()
                +" geographic="+info.isGeographic()+" domain="+info.getDomainEnvelope());
            if (!PageCRS.hasCanvas(crs) || !PageCRS.NAMES.get(srs).equals(crs.getName().getCode())
                || !axes.getAxis(0).getDirection().equals(AxisDirection.EAST)
                || !axes.getAxis(1).getDirection().equals(AxisDirection.SOUTH)
                || !info.isSRSRecognised() || !info.isAxisXY() || info.isGeographic())
                throw new IllegalStateException("SRS fallback or unexpected frame prohibited");
        }
        for (String local : List.of("sfWithin","sfContains","sfTouches","sfIntersects",
                                    "sfDisjoint","getSRID")) {
            var factory = FunctionRegistry.get().get("http://www.opengis.net/def/function/geosparql/"+local);
            if (factory==null) throw new IllegalStateException("Missing " + local);
            System.out.println("geof:" + local + " registry=" + factory.getClass().getName());
        }
        var dataset=DatasetFactory.create();
        RDFDataMgr.read(dataset.getDefaultModel(),Path.of(args[0]).toUri().toString(),Lang.TURTLE);
        if(args.length>3) org.apache.jena.update.UpdateAction.parseExecute(Files.readString(Path.of(args[3])),dataset);
        String query=Files.readString(Path.of(args[1]),StandardCharsets.UTF_8);
        try (var execution=QueryExecutionFactory.create(query,dataset);
             var stream=Files.newOutputStream(Path.of(args[2]))) {
            ResultSetFormatter.outputAsJSON(stream,execution.execSelect());
        }
    }
}
