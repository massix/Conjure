(ns conjure.server
  (:require [clojure.data.json :as json]
            [clojure.string :as string]
            [conjure.kitty :as kitty]
            [conjure.xkcd.connector :as connector]
            [conjure.xkcd.core :as core]
            [reitit.ring :as ring]
            [ring.adapter.jetty :refer [run-jetty]]
            [ring.middleware.params :refer [wrap-params]]))

(defn- respond [status body]
  {:status status
   :headers {"Content-Type" "application/json"}
   :body (json/write-str body)})

(defn- query-size [{:strs [rows cols]}]
  (let [r (some-> rows parse-long)
        c (some-> cols parse-long)]
    (when (and (some? r) (some? c) (< 5 r 1000) (< 0 c 1000))
      [r c])))

(defn- comic-response [{:keys [comic image]} size]
  (if comic
    (respond 200 {:comic comic :image (kitty/image image size)})
    (respond 404 {:error "Comic not found"})))

(defn- fetch-latest []
  (when-let [comic (connector/fetch-comic)]
    {:comic comic
     :image (:data (connector/fetch-image comic))}))

(defn- log [handler]
  (fn [{:keys [uri request-method remote-addr]
        {:strs [host user-agent]} :headers
        :as request}]
    (let [response (handler request)]
      (println
       (format "'%s %s', user agent '%s', host '%s', from '%s' -> status [%d]"
               (some-> request-method name string/upper-case)
               uri
               (or user-agent "not declared")
               (or host "not declared")
               remote-addr
               (:status response)))
      response)))

(def ^:private app
  (->
   (ring/router
    [["/api/v1/random" {:get (fn [{:keys [query-params]}] (comic-response (core/fetch-random-comic) (query-size query-params)))}]
     ["/api/v1/latest" {:get (fn [{:keys [query-params]}] (comic-response (fetch-latest) (query-size query-params)))}]
     ["/api/v1/:id" {:get (fn [{:keys [query-params] {:keys [id]} :path-params}]
                            (let [n (parse-long id)]
                              (if (pos-int? n)
                                (comic-response (core/fetch-or-cache n) (query-size query-params))
                                (respond 400 {:error "Invalid ID provided"}))))}]]
    {:conflicts nil})
   ring/ring-handler
   wrap-params
   log))

(defn start-server
  ([bind port]
   (run-jetty app {:host bind :port port :join? true}))
  ([bind] (start-server bind 8080)))
