[private]
default:
    just -l

test:
    clojure -T:build test

run args="":
    clojure -M -m conjure.main {{ args }}

run-uber args="": (uber "true")
    java \
        -Djava.awt.headless=true \
        -XX:TieredStopAtLevel=1 \
        -jar target/conjure-*-standalone.jar {{ args }}

build:
    clojure -T:build compile

uber release="false":
    if [[ "{{ release }}" = "true" ]]; then \
        RELEASE=1 clojure -T:build uber; \
    else \
        clojure -T:build uber; \
    fi

clean:
    clojure -T:build clean
