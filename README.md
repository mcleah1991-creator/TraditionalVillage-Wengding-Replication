# TraditionalVillage and spatial relations in Wengding

Replication materials for “Ontology-Based Semantic Modeling and Computational Analysis of Spatial Relations in Traditional Villages: A Case Study of Wengding Village”.

## Quick start

Use a JDK 21 (both java and javac), Python 3.12 and a fresh virtual environment. Run from the repository root. Set JAVA_HOME to the JDK root if it is not on PATH. The first run needs network access to Maven Central unless the required JARs are already cached. No map or thesis download is needed.

```sh
python -m pip install -r requirements.txt
python verify.py --fetch --out results
```

For an offline run with a populated Maven directory, use `python verify.py --repo /path/to/repository --out repeat`. Choose a new output directory for each run. The driver verifies the SHA-256 values in engine/jars.json before compilation. It uses 46 runtime JARs. An Apache SIS warning about an unset SIS_DATA directory may appear. A successful run ends with PASS. Timing depends on downloads and local software.

## What can be checked with the public files

1. **Ontology.** Open ontology/TraditionalVillage_v1.4.2_candidate_public.owx in an OWL/XML editor. This public export preserves the ontology and version IRIs, declarations, logical axioms, eight import references and local English and Chinese labels. It omits other annotations, including third-party scope notes. It is not a byte-identical copy of the annotated research file. The driver inspects the version IRI, checks the counts of local classes, object properties and data properties (104, 50 and 1), and checks the local vocabulary used by the data and QJ03 against declarations. External imports may need network access in an editor. This test neither loads imports nor performs OWL reasoning. The queries use explicit instance statements.
2. **Place roles, Table 4.** ritual/2015.trig retains the 2015 occurrence graph g:B and five statement links in g:auxB. ritual/roles.rq selects immediate events with a P7 or P26 link to the square. Filter the four rows to venue to recover three activities (weave, collect, protect). The return journey reached the square at 19:45 according to the contextual reading of its destination. The source states the forest origin (P27, F08). The square destination (P26, F09) is interpreted. The arrival time does not date the start of the subsequent rite.
3. **Synthetic comparison, Table 7.** synthetic/synthetic.ttl uses fictional CRS84 coordinates. Main shares Frame1 with the three paths. Alt is a separate frame control, despite having the same CRS. The five original SELECT queries in synthetic/queries are checked against expected.json. Membership before containment gives A and B. Type plus containment gives A and C. The joint query gives A only. The fourth query retains true and false values and the fifth checks the two frames. Synthetic labels are unrelated to map sheets A and B.
4. **Additional script check.** synthetic/drop.ru removes only the direct links to A and B in memory. The joint query then returns no rows. A and C still match type plus containment and both reified records remain. This is a software check, separate from the Wengding ablation in Table 6.
5. **Two implementations.** synthetic/topology.rq and verify.py compare Jena/JTS with Shapely/GEOS for three synthetic path–area pairs and five predicates. The 15 decisions have true counts 2, 2, 1, 2 and 0 in the order within, reverse contains, disjoint, intersects and touches. Only contains reverses arguments. These are not additional Wengding observations.

## Case-specific scripts and limits

case/EXP3_1_Joint_Query.rq is the full QJ03 used for the village. It includes the fixed graph identifiers, page reference, local frame and evidence projection. Its inputs differ from the deliberately separate synthetic adaptation. case/Before_Within.rq omits the containment test. case/Type_Only.rq retains type and spatial containment while omitting membership. The three SPARQL Updates in case/drop_*.ru implement original C01–C03 conditions as executable equivalents of the graph edits. Run each on a fresh copy. Reification alone cannot supply a missing direct edge.

| Condition | QJ03 | Type plus containment |
|---|---|---|
| Intact | LaneN, LaneW | LaneN, LaneW |
| Remove north | LaneW | LaneN, LaneW |
| Remove west | LaneN | LaneN, LaneW |
| Remove both | Empty | LaneN, LaneW |

case/Fig6C_matrix.csv contains only the published-figure labels and Boolean results. It allows counting 35 true and 70 false values. It cannot reconstruct the spatial inputs.

Only authorized holders of the original combined case graph can run the following optional command. Keep its outputs private.

```sh
python verify.py --fetch --case /path/to/EXP3_1_Input.ttl --out private-results
```

The optional driver compiles the original PageCRS adapter locally against pinned Jena 5.5.0 source code. It supplies the two engineering frames and their finite pixel bounds. It does not change the topology predicates. It replays QJ03 and its controls and adds WKT bindings to the local projection of case/topology.rq for comparison. The check covers 21 pairs and 105 decisions (true counts 7, 7, 14, 7, 0). Original planning files, map imagery, georeferenced data, local case geometries and extraction variants are excluded. The public test does not reproduce the 105 case decisions from geometry or the 245-combination sensitivity analysis.

## Sources and reuse

Source C in ritual/evidence.csv is Sarah Coulouma (2018), *Une ethno-histoire des Wa-Paraok de Wengding (Yunnan, Chine)*, Aix-Marseille Université, [doctoral thesis](https://theses.fr/2018AIXM0610), pp. 145–148 and 191–195. S01 marks direct source evidence and S03 marks contextual interpretation in the selected rows. The graph contains structured research annotations. The original quotations, thesis, photographs and maps are excluded.

The ontology refers to [CIDOC CRM and its extensions](https://cidoc-crm.org/), [BOT](https://w3c-lbd-cg.github.io/bot/) and [GeoSPARQL](https://www.ogc.org/standard/geosparql/). The external ontologies are not bundled. The Jena source and dependencies are fetched separately. Their respective terms apply. Public access to these materials does not grant a separate redistribution license. For questions about restricted case data, contact the corresponding author of the article.
