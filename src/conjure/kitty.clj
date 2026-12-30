(ns conjure.kitty
  (:import (java.io ByteArrayInputStream)
           (java.util Base64)
           (org.jline.terminal TerminalBuilder)
           (javax.imageio ImageIO)))

(defn- img->base64 [^bytes png]
  (let [result (ImageIO/read (ByteArrayInputStream. png))]
    {:data (.encodeToString (Base64/getEncoder) png)
     :width (.getWidth result)
     :height (.getHeight result)}))

(defn- terminal-size []
  (with-open [term (-> (TerminalBuilder/builder)
                       (.system true)
                       (.dumb true)
                       (.build))]
    (let [rows (.getHeight term)
          cols (.getWidth term)]
      (when (and (pos? rows) (pos? cols))
        [rows cols]))))

(defn- fit [width height [rows cols]]
  (when (and rows cols)
    (let [max-rows (- rows 5)
          ratio (/ height width)
          needed (* cols 0.5 ratio)]
      (if (> needed max-rows)
        (str "r=" max-rows ",")
        (str "c=" cols ",")))))

(defn- escape-chunks [{:keys [data height width]} size]
  (let [chunks (map #(apply str %) (partition-all 4096 data))
        last-i (dec (count chunks))]
    (apply str
           (map-indexed
            (fn [i chunk]
              (str "\u001b_G"
                   (when (zero? i) (str "a=T,f=100,q=2," (fit width height size)))
                   "m=" (if (= i last-i) 0 1) ";"
                   chunk
                   "\u001b\\"))
            chunks))))

(defn image
  ([^bytes png] (image png (terminal-size)))
  ([^bytes png size] (escape-chunks (img->base64 png) size)))
