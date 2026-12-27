(ns conjure.kitty-test
  (:require [conjure.kitty :as kitty]
            [clojure.string :refer [trim]]
            [clojure.test :as t]
            [clojure.java.io :as io]))

(defn load-img [name]
  (with-open [in (io/input-stream (io/resource name))]
    (.readAllBytes in)))

(t/deftest can-convert-png-image-to-base64
  (let [expected (slurp (io/resource "experimental_astrophysics.png.b64"))
        {:keys [data]} (#'kitty/img->base64 (load-img "experimental_astrophysics.png"))]
    (t/is (= (trim expected) data))))

(t/deftest can-convert-jpg-image-to-base64
  (let [expected (slurp (io/resource "hedgeclipper.jpg.b64"))
        {:keys [data]} (#'kitty/img->base64 (load-img "hedgeclipper.jpg"))]
    (t/is (= (trim expected) data))))

(t/deftest can-read-image-information-jpg
  (let [{:keys [height width]} (#'kitty/img->base64 (load-img "hedgeclipper.jpg"))]
    (t/are [x y] (= x y)
      height 429
      width 400)))

(t/deftest can-read-image-information-png
  (let [{:keys [height width]} (#'kitty/img->base64 (load-img "experimental_astrophysics.png"))]
    (t/are [x y] (= x y)
      height 490
      width 317)))
