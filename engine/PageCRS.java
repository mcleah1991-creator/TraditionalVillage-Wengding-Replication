package org.apache.jena.geosparql.implementation;

import java.util.Map;
import org.apache.sis.measure.Units;
import org.apache.sis.referencing.CRS;
import org.apache.sis.referencing.crs.DefaultEngineeringCRS;
import org.apache.sis.referencing.cs.DefaultCartesianCS;
import org.apache.sis.referencing.cs.DefaultCoordinateSystemAxis;
import org.apache.sis.referencing.datum.DefaultEngineeringDatum;
import org.opengis.referencing.crs.CoordinateReferenceSystem;
import org.opengis.referencing.crs.EngineeringCRS;
import org.opengis.referencing.cs.AxisDirection;
import org.opengis.util.FactoryException;

/** Page-local continuous pixel coordinates. No transformations to Earth or between pages. */
public final class PageCRS {
    public static final Map<String,String> NAMES = Map.of(
        "urn:uuid:6baa1592-1d58-5c84-bf8c-34c51c423ac7","PL09-Im0-501-S3",
        "urn:uuid:c78fc14b-d78b-50cd-a08a-22ca169c3aa9","PL15-Im0-1176-S3"
    );

    private static DefaultCoordinateSystemAxis axis(String name, String shortName, AxisDirection direction, int max) {
        return new DefaultCoordinateSystemAxis(Map.of("name",name,
            DefaultCoordinateSystemAxis.MINIMUM_VALUE_KEY,0.0,
            DefaultCoordinateSystemAxis.MAXIMUM_VALUE_KEY,(double)max,
            DefaultCoordinateSystemAxis.RANGE_MEANING_KEY,org.opengis.referencing.cs.RangeMeaning.EXACT),
            shortName,direction,Units.PIXEL);
    }

    public static CoordinateReferenceSystem resolve(String uri) throws FactoryException {
        String frame = NAMES.get(uri);
        if (frame==null) return CRS.forCode(uri);
        var datum = new DefaultEngineeringDatum(Map.of("name",frame+" upper-left canvas edge"));
        var xy = new DefaultCartesianCS(Map.of("name","Continuous page pixels"),
            axis("Page x (right)","x",AxisDirection.EAST,frame.startsWith("PL09")?6623:4960),
            axis("Page y (down)","y",AxisDirection.SOUTH,frame.startsWith("PL09")?4678:3503));
        return new DefaultEngineeringCRS(Map.of("name",frame,"remarks",uri),datum,xy);
    }

    public static boolean hasCanvas(CoordinateReferenceSystem crs) {
        return crs instanceof EngineeringCRS && NAMES.containsValue(crs.getName().getCode())
            && crs.getCoordinateSystem().getDimension()==2
            && crs.getCoordinateSystem().getAxis(0).getUnit().equals(Units.PIXEL)
            && crs.getCoordinateSystem().getAxis(1).getUnit().equals(Units.PIXEL);
    }
}
