(ns conjure.xkcd.cache
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn]))

(def ^:dynamic *cache-dir*
  (str (System/getProperty "user.home") "/.cache/xkcd"))

(defn- comic-file ^java.io.File [num]
  (when-not (pos-int? num)
    (throw (ex-info "Num must be a positive number" {:num num})))
  (-> (str *cache-dir* "/" num ".edn")
      (io/file)))

(defn store-comic
  "Stores a comic in the cache, avoids rewriting if it already exists"
  [{:keys [num] :as comic}]
  (let [f (comic-file num)]
    (io/make-parents f)
    (when-not (.exists f)
      (spit f (pr-str comic)))))

(defn load-comic
  "Loads a comic from the cache, returns nil if no cache exists for the given num"
  [num]
  (let [f (comic-file num)]
    (when (.exists f)
      (edn/read-string (slurp f)))))

(defn delete-cache
  "Deletes the whole cache folder"
  []
  (when (.exists (io/file *cache-dir*))
    (run! io/delete-file
          (reverse (file-seq (io/file *cache-dir*))))))
