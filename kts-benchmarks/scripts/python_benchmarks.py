"""The benchmarks of kts.macrofocus.com in Python: polars-st (Polars DataFrames, GEOS through Rust) and Shapely 2 (GEOS
through NumPy), on the same data and operations as the Kotlin harness (src/commonMain/.../CoreBenchmarks.kt).

    python python_benchmarks.py <data dir> <polars|shapely> <rounds>

Prints one JSON object per operation, as the Kotlin harness. Polars runs on POLARS_MAX_THREADS threads (all cores
unless set); Shapely on one.
"""
import json
import platform
import statistics
import sys
import time

import numpy as np
import polars as pl
import polars_st as st
import shapely

data_dir, library, rounds = sys.argv[1], sys.argv[2], int(sys.argv[3])


def read(name, columns):
    return pl.read_csv(f"{data_dir}/{name}", separator="\t", has_header=False, new_columns=columns, quote_char=None,
                       schema_overrides={c: pl.Utf8 for c in columns if c != "x" and c != "y"})


provinces_raw = read("admin1.tsv", ["key", "hex"])
countries_raw = read("admin0.tsv", ["key", "hex"])
points_raw = pl.read_csv(f"{data_dir}/points.tsv", separator="\t", has_header=False, new_columns=["x", "y"])

if library == "polars":
    threads = pl.thread_pool_size()
    implementation = f"polars-st {st.__version__ if hasattr(st, '__version__') else ''}".strip() + f" ({threads} thread{'s' if threads > 1 else ''})"
else:
    implementation = f"Shapely {shapely.__version__} (GEOS {shapely.geos_version_string})"
platform_name = f"Python {platform.python_version()}"


def measure(operation, block):
    block()  # warm-up
    runs = []
    check = None
    for _ in range(rounds):
        start = time.perf_counter()
        check = block()
        runs.append((time.perf_counter() - start) * 1000)
    print(json.dumps({"implementation": implementation, "platform": platform_name, "operation": operation,
                      "ms": round(statistics.median(runs), 1), "runs": [round(r, 1) for r in runs], "check": str(check)}),
          flush=True)


if library == "polars":
    def parse(frame):
        return frame.select(pl.col("key"), st.from_wkb(pl.col("hex").str.decode("hex")).alias("geometry"))

    provinces = parse(provinces_raw)
    countries = parse(countries_raw)
    geometry = pl.col("geometry")

    measure("Parse WKB", lambda: parse(provinces_raw).select(geometry.st.count_coordinates().sum()).item())
    measure("Area and length", lambda: int(provinces.select(geometry.st.area().sum() + geometry.st.length().sum()).item()))
    measure("Validity", lambda: provinces.select(geometry.st.is_valid().sum()).item())
    measure("Centroid and convex hull", lambda: int(provinces.select(
        geometry.st.centroid().st.x().sum() + geometry.st.convex_hull().st.count_coordinates().sum()).item()))
    measure("Simplify", lambda: provinces.select(geometry.st.simplify(0.01, preserve_topology=True).st.count_coordinates().sum()).item())
    measure("Buffer", lambda: countries.select(geometry.st.buffer(0.1, quad_segs=8).st.count_coordinates().sum()).item())
    measure("Dissolve", lambda: provinces.group_by("key").agg(geometry.st.union_all())
            .select(geometry.st.count_coordinates().sum()).item())

    def join():
        points = st.GeoDataFrame(points_raw.select(st.point(pl.concat_list("x", "y")).alias("geometry")))
        return points.st.sjoin(provinces, predicate="intersects").height

    measure("Point in polygon join", join)
    measure("Write WKT", lambda: provinces.select(geometry.st.to_wkt(rounding_precision=None).str.len_bytes().sum()).item())
else:
    keys = provinces_raw["key"].to_numpy()

    def parse(frame):
        return shapely.from_wkb(frame["hex"].to_numpy())

    provinces = parse(provinces_raw)
    countries = parse(countries_raw)

    measure("Parse WKB", lambda: int(shapely.get_num_coordinates(parse(provinces_raw)).sum()))
    measure("Area and length", lambda: int(shapely.area(provinces).sum() + shapely.length(provinces).sum()))
    measure("Validity", lambda: int(shapely.is_valid(provinces).sum()))
    measure("Centroid and convex hull", lambda: int(shapely.get_x(shapely.centroid(provinces)).sum()
                                                   + shapely.get_num_coordinates(shapely.convex_hull(provinces)).sum()))
    measure("Simplify", lambda: int(shapely.get_num_coordinates(shapely.simplify(provinces, 0.01, preserve_topology=True)).sum()))
    measure("Buffer", lambda: int(shapely.get_num_coordinates(shapely.buffer(countries, 0.1, quad_segs=8)).sum()))

    def dissolve():
        order = np.argsort(keys, kind="stable")
        groups = np.split(order, np.unique(keys[order], return_index=True)[1][1:])
        return int(sum(shapely.get_num_coordinates(shapely.union_all(provinces[g])) for g in groups))

    measure("Dissolve", dissolve)

    def join():
        tree = shapely.STRtree(provinces)
        points = shapely.points(points_raw["x"].to_numpy(), points_raw["y"].to_numpy())
        return tree.query(points, predicate="intersects").shape[1]

    measure("Point in polygon join", join)
    measure("Write WKT", lambda: int(sum(len(w) for w in shapely.to_wkt(provinces, rounding_precision=-1))))
