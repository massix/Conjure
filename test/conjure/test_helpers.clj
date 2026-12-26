(ns conjure.test-helpers
  (:require [conjure.xkcd.cache :as cache]))

(defn with-temp-cache [run-test]
  (let [dir (str (java.nio.file.Files/createTempDirectory
                  "xkcd-test"
                  (make-array java.nio.file.attribute.FileAttribute 0)))]
    (binding [cache/*cache-dir* dir]
      (try
        (run-test)
        (finally (cache/delete-cache))))))

