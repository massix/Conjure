(ns conjure.main
  (:require [conjure.xkcd.connector :as connector]
            [conjure.xkcd.core :refer [fetch-or-cache fetch-random-comic]]
            [conjure.kitty :as kitty]
            [clojure.java.io :as io])
  (:gen-class))

(def version
  (let [v (io/resource "version.txt")]
    (if (nil? v) "dev" (slurp v))))

(defn- format-comic
  "Returns a string with the comic's number, title, and alt text"
  [{:keys [num title alt img]}]
  (format "[%d] '%s'\n%s\n\n%s" num title (kitty/image img) alt))

(defn- out
  ([id]
   (or (some-> (fetch-or-cache id) format-comic)
       (str "Comic " id " not found")))
  ([] (-> (connector/fetch-comic) format-comic)))

(def ^:private error-msg "It looks like you are not connected to the Internet :(")

(defn -main [& [arg]]
  (when (or (= "-v" arg)
            (= "--version" arg)
            (= "version" arg))
    (-> (format "Conjure %s" version) println)
    (System/exit 0))
  (println
   (try
     (case arg
       nil (out)
       "random" (or (some->
                     (fetch-random-comic)
                     format-comic)
                    "No comic found")
       (let [id (parse-long arg)]
         (if (pos-int? id)
           (out id)
           (str "Invalid comic id: " arg))))
     (catch java.net.ConnectException _ error-msg)
     (catch java.net.SocketTimeoutException _ error-msg)
     (catch java.net.UnknownHostException _ error-msg))))
