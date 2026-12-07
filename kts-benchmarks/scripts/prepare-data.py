"""Writes the input of the benchmarks to <data dir>: the provinces (admin 1) and countries (admin 0) of Natural Earth
1:10m (public domain, https://www.naturalearthdata.com) as `<ADM0_A3>\t<hex WKB>` lines, and 1,000,000 random points
(seed 42) as `<x>\t<y>` lines.

    python prepare-data.py <data dir>     (needs pyogrio, shapely and numpy; downloads about 20 MB)
"""
import io
import sys
import urllib.request
import zipfile
from pathlib import Path

import numpy as np
import pyogrio.raw as raw
import shapely

data = Path(sys.argv[1] if len(sys.argv) > 1 else "data")
data.mkdir(parents=True, exist_ok=True)
NATURAL_EARTH = "https://naciscdn.org/naturalearth/10m/cultural/"


def download(name):
    target = data / "natural-earth" / name
    if not (target / f"{name}.shp").exists():
        with urllib.request.urlopen(NATURAL_EARTH + name + ".zip") as response:
            zipfile.ZipFile(io.BytesIO(response.read())).extractall(target)
    return target / f"{name}.shp"


def dump(shp, column, out):
    _, _, geometries, fields = raw.read(shp, columns=[column])
    shapes = shapely.from_wkb(geometries)
    kept = ~shapely.is_empty(shapes) & ~shapely.is_missing(shapes)
    with open(data / out, "w") as f:
        for key, shape in zip(fields[0][kept], shapes[kept]):
            f.write(f"{key}\t{shapely.to_wkb(shape, hex=True, output_dimension=2)}\n")
    print(out, kept.sum(), "geometries,", shapely.get_num_coordinates(shapes[kept]).sum(), "vertices")


dump(download("ne_10m_admin_1_states_provinces"), "adm0_a3", "admin1.tsv")
dump(download("ne_10m_admin_0_countries"), "ADM0_A3", "admin0.tsv")
rng = np.random.default_rng(42)
n = 1_000_000
xs, ys = rng.uniform(-180, 180, n), rng.uniform(-60, 80, n)
with open(data / "points.tsv", "w") as f:
    for x, y in zip(xs, ys):
        f.write(f"{x:.6f}\t{y:.6f}\n")
print("points.tsv", n, "points")
