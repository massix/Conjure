(ns conjure.main
  (:require [clojure.java.io :as io]
            [conjure.kitty :as kitty]
            [conjure.server :as server]
            [conjure.xkcd.connector :as connector]
            [conjure.xkcd.core :as core])
  (:gen-class))

(def version
  (let [v (io/resource "version.txt")]
    (if (nil? v) "dev" (slurp v))))

(defn- format-comic
  "Returns a string with the comic's number, title, and alt text"
  [{:keys [comic image]}]
  (format "[%d] '%s'\n%s\n\n%s" (:num comic) (:title comic) (kitty/image image) (:alt comic)))

(defn- out
  ([id]
   (or (some-> (core/fetch-or-cache id) format-comic)
       (str "Comic " id " not found")))
  ([] (when-let [comic (connector/fetch-comic)]
        (format-comic {:comic comic
                       :image (:data (connector/fetch-image comic))}))))

(def ^:private error-msg "It looks like you are not connected to the Internet :(")

(defn -main [& [arg]]
  (when (or (= "-v" arg)
            (= "--version" arg)
            (= "version" arg))
    (-> (format "Conjure %s" version) println)
    (System/exit 0))
  (when (= "serve" arg)
    (server/start-server "0.0.0.0" 8080))
  (println
   (try
     (case arg
       nil (out)
       "random" (or (some->
                     (core/fetch-random-comic)
                     format-comic)
                    "No comic found")
       (let [id (parse-long arg)]
         (if (pos-int? id)
           (out id)
           (str "Invalid comic id: " arg))))
     (catch java.net.ConnectException _ error-msg)
     (catch java.net.SocketTimeoutException _ error-msg)
     (catch java.net.UnknownHostException _ error-msg))))
