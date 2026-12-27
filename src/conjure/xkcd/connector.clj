(ns conjure.xkcd.connector
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io])
  (:import (java.io ByteArrayOutputStream)
           (javax.imageio ImageIO)))

(def ^:private base-url "https://xkcd.com")

(defn- comic-url
  ([] (str base-url "/info.0.json"))
  ([id]
   (when-not (pos-int? id)
     (throw (ex-info "id must be a positive number" {:id id})))
   (str base-url "/" id "/info.0.json")))

(defn- http-get [url & {:keys [timeout] :or {timeout 30000}}]
  (let [conn (doto (.openConnection (java.net.URL. url))
               (.setConnectTimeout timeout)
               (.setReadTimeout timeout))]
    (with-open [in (.getInputStream conn)]
      (slurp in))))

(defn- fetch [url]
  (try
    (-> (http-get url :timeout 5000)
        (json/read-str :key-fn keyword))
    (catch java.io.FileNotFoundException _ nil)))

(defn fetch-comic
  "Returns a comic from XKCD"
  ([id] (fetch (comic-url id)))
  ([] (fetch (comic-url))))

(defn fetch-image
  "Fetches the img of a comic, returns the same image in PNG format."
  [{:keys [img]}]
  (with-open [in (io/input-stream img)
              buf (ByteArrayOutputStream.)]
    (let [result (ImageIO/read in)]
      (ImageIO/write result "png" buf)
      {:data (.toByteArray buf)
       :height (.getHeight result)
       :width (.getWidth result)})))
