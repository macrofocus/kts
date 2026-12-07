;; tag::clojure[]
(import '(org.locationtech.jts.geom GeometryFactory Coordinate)
        '(org.locationtech.jts.io WKTReader))

(def factory (GeometryFactory.))
(def reader (WKTReader. factory))

(def a (.read reader "POLYGON ((0 0, 10 0, 10 10, 0 10, 0 0))"))
(def b (.read reader "POLYGON ((5 5, 15 5, 15 15, 5 15, 5 5))"))

(println (str (.intersection a b)))        ; POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))
(println (.getArea (.union a b)))          ; 175.0

;; Which of these points fall in a?
(def points (for [x (range 0 20 4)] (.createPoint factory (Coordinate. x 2.0))))
(println (count (filter #(.contains a %) points)))  ; 2
;; end::clojure[]

(assert (= "POLYGON ((5 10, 10 10, 10 5, 5 5, 5 10))" (str (.intersection a b))))
(assert (= 175.0 (.getArea (.union a b))))
(assert (= 2 (count (filter #(.contains a %) points))))
