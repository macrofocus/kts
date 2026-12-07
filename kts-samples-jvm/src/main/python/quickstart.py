"""KTS from Python with JPype (pip install JPype1): the JVM runs in the Python process, the geometries are Java
objects. KTS_CLASSPATH lists kts-core-jvm.jar and kotlin-stdlib.jar (the Gradle task runPythonSample sets it)."""
import os

# tag::python[]
import jpype
import jpype.imports

jpype.startJVM(classpath=os.environ["KTS_CLASSPATH"].split(os.pathsep))

from org.locationtech.jts.geom import Coordinate, GeometryFactory  # noqa: E402
from org.locationtech.jts.io import WKTReader  # noqa: E402

factory = GeometryFactory()
reader = WKTReader(factory)

a = reader.read("POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))")
b = reader.read("POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))")
print(a.intersection(b))            # POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
print(a.union(b).getArea())         # 175.0

point = factory.createPoint(Coordinate(12.0, 12.0))
print(b.contains(point))            # True
# end::python[]

assert str(a.intersection(b)) == "POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))"
assert a.union(b).getArea() == 175.0
assert b.contains(point)
