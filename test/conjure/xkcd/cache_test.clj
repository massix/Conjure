(ns conjure.xkcd.cache-test
  (:require [clojure.test :as t]
            [conjure.xkcd.cache :as cache]
            [clojure.java.io :as io]
            [conjure.test-helpers :refer [with-temp-cache]]))

(t/use-fixtures :each with-temp-cache)

;; We can store a comic
(t/deftest store-comic-test
  (let [comic {:num 1 :title "Barrel" :alt "Alternative"}]
    (cache/store-comic comic)
    (let [f (io/file (str cache/*cache-dir* "/1.edn"))]
      (t/is (.exists f))
      (t/is (= (pr-str comic) (slurp f))))))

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

;; We can load a comic
(t/deftest load-comic-test
  (let [comic {:num 3 :title "Third" :alt "Third comic"}]
    (cache/store-comic comic)
    (let [retrieved (cache/load-comic 3)]
      (t/is (= comic retrieved)))))

;; Loading a non-cached comic should give a nil result
(t/deftest load-comic-nocache-test
  (t/is (nil? (cache/load-comic 1))))
