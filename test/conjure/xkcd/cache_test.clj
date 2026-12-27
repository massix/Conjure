(ns conjure.xkcd.cache-test
  (:require [clojure.test :as t]
            [conjure.xkcd.cache :as cache]
            [clojure.java.io :as io]
            [conjure.test-helpers :refer [with-temp-cache]])
  (:import (javax.imageio ImageIO)))

(t/use-fixtures :each with-temp-cache)

;; We can store a comic
(t/deftest store-comic-test
  (let [comic {:num 1 :title "Barrel" :alt "Alternative"}]
    (cache/store-comic comic)
    (let [f (io/file (str cache/*cache-dir* "/1.edn"))]
      (t/is (.exists f))
      (t/is (= (pr-str comic) (slurp f))))))

(t/deftest is-comic-in-cache-test
  (let [comic-file (str cache/*cache-dir* "/1.edn")
        img-file (str cache/*cache-dir* "/1.png")]
    (spit comic-file "test")
    (spit img-file "test")
    (t/is (cache/is-comic-in-cache? 1))
    (t/is (not (cache/is-comic-in-cache? 2)))))

;; We can store and load an image into cache
(t/deftest store-load-image-test
  (let [num 345
        img-bytes (with-open [in (io/input-stream (io/resource "experimental_astrophysics.png"))
                              out (java.io.ByteArrayOutputStream.)]
                    (io/copy in out)
                    (.toByteArray out))
        file-result (str cache/*cache-dir* "/" num ".png")]
    (cache/store-image num img-bytes)
    (t/is (.exists (io/file file-result)))
    (let [result (cache/load-image num)
          decoded (ImageIO/read (java.io.ByteArrayInputStream. result))]
      (t/is (java.util.Arrays/equals img-bytes result))
      (t/is (= 317 (.getWidth decoded)))
      (t/is (= 490 (.getHeight decoded))))))

;; We can retrieve both comic and image for a given comic
(t/deftest store-and-load-everything
  (let [comic-file (str cache/*cache-dir* "/1.edn")
        image-file (str cache/*cache-dir* "/1.png")
        image-bytes (.getBytes "test-image" "UTF-8")]
    (with-open [out (io/output-stream image-file)]
      (.write out image-bytes))
    (spit comic-file (pr-str {:num 1 :title "Test Title" :alt "Test Alt"}))
    (let [result (cache/load-comic-and-image 1)]
      (t/are [x y] (= x y)
        (:title (:comic result)) "Test Title"
        (:alt (:comic result)) "Test Alt")
      (t/is (java.util.Arrays/equals image-bytes (:image result))))))

;; We only accept positive integers for the :num key
(t/deftest exceptions-test
  (t/is
   (thrown-with-msg? clojure.lang.ExceptionInfo #"positive number" (cache/store-comic {:num "abc" :title "Wrong num" :alt "Should throw"})))
  (t/is
   (thrown-with-msg? clojure.lang.ExceptionInfo #"positive number" (cache/load-comic "abc"))))

;; Storing a comic twice should not modify the already stored comic
(t/deftest store-comic-twice-test
  (let [comic1 {:num 1 :title "Barrel" :alt "Alternative"}
        comic2 {:num 1 :title "Alternative Title" :alt "Alternative Text"}]
    (cache/store-comic comic1)
    (cache/store-comic comic2)
    (let [f (io/file (str cache/*cache-dir* "/1.edn"))]
      (t/is (.exists f))
      (t/is (= (pr-str comic1) (slurp f))))))

;; We can force to store a comic into the cache
(t/deftest store-comic-force-test
  (let [comic1 {:num 1 :title "Barrel" :alt "Alternative"}
        comic2 {:num 1 :title "New Title" :alt "New Alternative"}]
    (cache/store-comic comic1)
    (t/is (= comic1 (cache/load-comic 1)))
    (cache/store-comic comic2 :force true)
    (t/is (= comic2 (cache/load-comic 1)))))

;; We can load a comic
(t/deftest load-comic-test
  (let [comic {:num 3 :title "Third" :alt "Third comic"}]
    (cache/store-comic comic)
    (let [retrieved (cache/load-comic 3)]
      (t/is (= comic retrieved)))))

;; Loading a non-cached comic should give a nil result
(t/deftest load-comic-nocache-test
  (t/is (nil? (cache/load-comic 1))))
