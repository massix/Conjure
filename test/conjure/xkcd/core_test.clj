(ns conjure.xkcd.core-test
  (:require [conjure.xkcd.core :as core]
            [conjure.xkcd.connector :as connector]
            [conjure.test-helpers :refer [with-temp-cache]]
            [clojure.test :as t]
            [conjure.xkcd.cache :as cache]
            [clojure.java.io :as io]))

(defn- redef-fetch-comic [calls]
  (fn
    ([]
     (swap! calls inc)
     {:num 1234 :title "Random" :img (str (io/resource "experimental_astrophysics.png"))})
    ([id]
     (swap! calls inc)
     {:num id :title "Fake!" :img (str (io/resource "experimental_astrophysics.png"))})))

(t/use-fixtures :each with-temp-cache)

(t/deftest fetch-or-cache-test
  (let [calls (atom 0)]
    (with-redefs [connector/fetch-comic (redef-fetch-comic calls)]
      (core/fetch-or-cache 1)
      (core/fetch-or-cache 1)
      (core/fetch-or-cache 1)
      (t/is (= 1 @calls)))))

(t/deftest fetch-random-comic-test
  (let [calls (atom 0)]
    (with-redefs [connector/fetch-comic (redef-fetch-comic calls)
                  rand-int (constantly 41)]
      (core/fetch-random-comic)
      ;; Latest + comic 42
      (t/is (= 2 @calls))
      (core/fetch-random-comic)
      ;; Latest only since 42 is in cache already
      (t/is (= 3 @calls)))))

(t/deftest fetch-nil-comics-test
  (let [calls (atom 0)]
    (with-redefs [connector/fetch-comic (fn [_] nil)
                  cache/store-comic (fn [_] (swap! calls inc))
                  cache/store-image (fn [_] nil)]
      (doseq [id (range 1 11)]
        (t/is (nil? (core/fetch-or-cache id)))
        (t/is (zero? @calls))))))
