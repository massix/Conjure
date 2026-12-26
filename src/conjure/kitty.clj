(ns conjure.kitty
  (:require [clojure.java.io :as io])
  (:import (java.io ByteArrayOutputStream)
           (java.util Base64)
           (org.jline.terminal TerminalBuilder)
           (javax.imageio ImageIO)))

(defn- img->base64 [url]
  (with-open [in (io/input-stream url)
              out (ByteArrayOutputStream.)]
    (let [result  (ImageIO/read in)]
      (ImageIO/write result "png" out)
      {:data (.encodeToString (Base64/getEncoder) (.toByteArray out))
       :height (.getHeight result)
       :width (.getWidth result)})))

(defn- terminal-size []
  (with-open [term (-> (TerminalBuilder/builder)
                       (.system true)
                       (.dumb true)
                       (.build))]
    (let [rows (.getHeight term)
          cols (.getWidth term)]
      (when (and (pos? rows) (pos? cols))
        [rows cols]))))

(defn- fit [width height]
  (when-let [[rows cols] (terminal-size)]
    (let [max-rows (- rows 5)
          ratio (/ height width)
          needed (* cols 0.5 ratio)]
      (if (> needed max-rows)
        (str "r=" max-rows ",")
        (str "c=" cols ",")))))

(defn- escape-chunks [{:keys [data height width]}]
  (let [chunks (map #(apply str %) (partition-all 4096 data))
        last-i (dec (count chunks))]
    (apply str
           (map-indexed
            (fn [i chunk]
              (str "\u001b_G"
                   (when (zero? i) (str "a=T,f=100,q=2," (fit width height)))
                   "m=" (if (= i last-i) 0 1) ";"
                   chunk
                   "\u001b\\"))
            chunks))))

(defn image [url]
  (let [result (img->base64 url)]
    (escape-chunks result)))
