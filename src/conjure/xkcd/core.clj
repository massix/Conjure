(ns conjure.xkcd.core
  (:require [conjure.xkcd.connector :as connector]
            [conjure.xkcd.cache :as cache]))

(defn fetch-or-cache [id]
  (or (cache/load-comic-and-image id)
      (when-let [comic (connector/fetch-comic id)]
        (let [image (connector/fetch-image comic)]
          (cache/store-comic comic)
          (cache/store-image id (:data image))
          {:comic comic :image (:data image)}))))

(defn fetch-random-comic
  "Fetches a random comic from XKCD, nil if nothing is found."
  ([] (fetch-random-comic 3))
  ([max-attempts]
   (let [latest (:num (connector/fetch-comic))]
     (loop [attempt 0]
       (when (< attempt max-attempts)
         (or (fetch-or-cache (inc (rand-int latest)))
             (recur (inc attempt))))))))
