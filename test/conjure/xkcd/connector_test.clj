(ns conjure.xkcd.connector-test
  (:require [clojure.test :refer [deftest is are]]
            [conjure.xkcd.connector :as connector]
            [clojure.java.io :as io]))

(deftest comic-url-test
  (are [x y] (= x y)
    "https://xkcd.com/1234/info.0.json" (#'connector/comic-url 1234)
    "https://xkcd.com/info.0.json" (#'connector/comic-url))
  (is (thrown-with-msg? clojure.lang.ExceptionInfo #"positive number" (#'connector/comic-url "abc")))
  (is (thrown-with-msg? clojure.lang.ExceptionInfo #"positive number" (#'connector/comic-url -14))))

(deftest fetch-test
  (with-redefs [connector/fetch identity]
    (are [x y] (= x y)
      "https://xkcd.com/info.0.json" (connector/fetch-comic)
      "https://xkcd.com/1234/info.0.json" (connector/fetch-comic 1234))))

(deftest fetch-image-test
  (let [result (connector/fetch-image {:img (io/resource "experimental_astrophysics.png")})]
    (are [x y] (= x y)
      (:width result) 317
      (:height result) 490)
    (is (not (nil? (:data result))))))
