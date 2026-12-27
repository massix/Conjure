(ns build
  (:refer-clojure :exclude [test compile])
  (:require [clojure.tools.build.api :as build]
            [clojure.string :as s]))

(def lib 'conjure/conjure)
(def base-version (-> (slurp "VERSION") s/trim-newline s/trim))
(def version
  (if (System/getenv "RELEASE")
    base-version
    (str base-version "-SNAPSHOT")))

(def class-dir "target/classes")
(def basis (build/create-basis {:project "deps.edn"}))
(def uber-file (format "target/%s-%s-standalone.jar" (name lib) version))

#_{:clojure-lsp/ignore [:clojure-lsp/unused-public-var]}
(defn clean [_]
  (build/delete {:path "target"}))

#_{:clojure-lsp/ignore [:clojure-lsp/unused-public-var]}
(defn compile [_]
  (build/copy-dir {:src-dirs ["src" "resources"] :target-dir class-dir})
  (build/compile-clj {:basis basis :src-dirs ["src"] :class-dir class-dir}))

#_{:clojure-lsp/ignore [:clojure-lsp/unused-public-var]}
(defn uber [_]
  (clean nil)
  (build/write-file {:path (str class-dir "/version.txt") :string version})
  (build/compile-clj {:basis basis
                      :class-dir class-dir
                      :ns-compile '[conjure.main]
                      :compile-opts {:direct-linking true
                                     :elide-meta [:doc]}
                      :bindings {#'clojure.core/*warn-on-reflection* true}})
  (build/uber {:class-dir class-dir
               :uber-file uber-file
               :basis basis
               :main 'conjure.main
               :manifest {"Enable-Native-Access" "ALL-UNNAMED"
                          "Implementation-Version" version}}))

#_{:clojure-lsp/ignore [:clojure-lsp/unused-public-var]}
(defn test [_]
  (let [basis (build/create-basis {:aliases [:test]})
        cmd (build/java-command {:basis basis
                                 :main 'clojure.main
                                 :main-args ["-m" "cognitect.test-runner"]})
        {:keys [exit]} (build/process cmd)]
    (when-not (zero? exit)
      (throw (ex-info "Tests failed" {:exit exit})))))
