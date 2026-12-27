(ns conjure.xkcd.cache
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn])
  (:import (java.io ByteArrayOutputStream)))

(def ^:dynamic *cache-dir*
  (str (System/getProperty "user.home") "/.cache/xkcd"))

(defn- comic-file ^java.io.File [num]
  (when-not (pos-int? num)
    (throw (ex-info "Num must be a positive number" {:num num})))
  (-> (str *cache-dir* "/" num ".edn")
      (io/file)))

(defn is-comic-in-cache? [num]
  (let [img-file (io/file (str *cache-dir* "/" num ".png"))
        edn-file (io/file (str *cache-dir* "/" num ".edn"))]
    (and (.exists img-file) (.exists edn-file))))

(defn store-comic
  "Stores a comic in the cache, avoids rewriting if it already exists"
  [{:keys [num] :as comic} & {:keys [force] :or {force false}}]
  (let [f (comic-file num)]
    (io/make-parents f)
    (when (or (not (.exists f)) force)
      (spit f (pr-str comic)))))

(defn store-image [num img & {:keys [force] :or {force false}}]
  (let [f (io/file (str *cache-dir* "/" num ".png"))]
    (when (or (not (.exists f)) force)
      (io/make-parents f)
      (with-open [out (io/output-stream f)]
        (.write out ^bytes img)))))

(defn load-comic
  "Loads a comic from the cache, returns nil if no cache exists for the given num"
  [num]
  (let [f (comic-file num)]
    (when (.exists f)
      (edn/read-string (slurp f)))))

(defn load-image [num]
  (let [f (io/file (str *cache-dir* "/" num ".png"))]
    (when (.exists f)
      (with-open [in (io/input-stream f)
                  out (ByteArrayOutputStream.)]
        (io/copy in out)
        (.toByteArray out)))))

(defn load-comic-and-image [num]
  (when (is-comic-in-cache? num)
    {:comic (load-comic num)
     :image (load-image num)}))

(defn delete-cache
  "Deletes the whole cache folder"
  []
  (when (.exists (io/file *cache-dir*))
    (run! io/delete-file
          (reverse (file-seq (io/file *cache-dir*))))))
