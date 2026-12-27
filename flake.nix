{
  description = "Playground for Clojure";
  inputs = {
    nixpkgs.url = "github:nixos/nixpkgs/nixos-unstable";
    flake-utils.url = "github:numtide/flake-utils";
  };

  outputs =
    { nixpkgs, flake-utils, ... }:
    flake-utils.lib.eachDefaultSystem (
      system:
      let
        pkgs = import nixpkgs { inherit system; };
        inherit (pkgs) lib;

        # Pre-fetch the Maven artifacts needed by the Clojure CLI (the :build
        # alias) and the project deps, so the package build itself is offline.
        mavenDeps = pkgs.stdenv.mkDerivation {
          pname = "conjure-maven-deps";
          version = "1";

          # Only deps.edn determines the fetched artifacts. Update outputHash
          # when the dependencies change.
          src = lib.fileset.toSource {
            root = ./.;
            fileset = ./deps.edn;
          };
          nativeBuildInputs = [ pkgs.clojure ];

          impureEnvVars = lib.fetchers.proxyImpureEnvVars;

          outputHashMode = "recursive";
          outputHashAlgo = "sha256";
          outputHash = "sha256-oUzBxPpdUP1NJlX8f4q1WMXp1c7wzKFTxtNKbxMbS1I=";

          dontFixup = true;

          buildPhase = ''
            runHook preBuild

            export HOME=$TMPDIR/home
            mkdir -p "$HOME"
            export CLJ_CONFIG=$TMPDIR/clj-config
            mkdir -p "$CLJ_CONFIG"
            export CLJ_CACHE=$TMPDIR/clj-cache
            export JAVA_OPTS="-Duser.home=$HOME"
            export CLJ_JVM_OPTS="-Duser.home=$HOME"

            clojure -P -T:build
            clojure -P

            runHook postBuild
          '';

          installPhase = ''
            runHook preInstall

            mkdir -p "$out"
            cp -r "$HOME/.m2/repository" "$out/repository"
            find "$out" -type f \( \
              -name '*.lastUpdated' \
              -o -name 'resolver-status.properties' \
              -o -name '_remote.repositories' \
            \) -delete

            runHook postInstall
          '';
        };

        conjure = pkgs.stdenv.mkDerivation {
          pname = "conjure";
          version = lib.strings.trim (builtins.readFile ./VERSION);

          src = ./.;
          nativeBuildInputs = [
            pkgs.clojure
            pkgs.openjdk27_headless
            pkgs.makeWrapper
          ];

          buildPhase = ''
            runHook preBuild

            export HOME=$TMPDIR/home
            mkdir -p "$HOME/.m2"
            cp -r ${mavenDeps}/repository "$HOME/.m2/repository"
            export CLJ_CONFIG=$TMPDIR/clj-config
            mkdir -p "$CLJ_CONFIG"
            export CLJ_CACHE=$TMPDIR/clj-cache
            export JAVA_OPTS="-Duser.home=$HOME"
            export CLJ_JVM_OPTS="-Duser.home=$HOME"

            RELEASE=1 clojure -T:build uber

            runHook postBuild
          '';

          installPhase = ''
            runHook preInstall

            mkdir -p "$out/bin" "$out/lib"
            cp target/conjure-*-standalone.jar "$out/lib/conjure.jar"
            makeWrapper ${pkgs.openjdk27_headless}/bin/java "$out/bin/conjure" \
              --add-flags "-Djava.awt.headless=true -XX:TieredStopAtLevel=1 -jar $out/lib/conjure.jar"

            runHook postInstall
          '';

          meta = {
            description = "Fetch and display xkcd comics in the terminal";
            license = lib.licenses.mit;
            mainProgram = "conjure";
          };
        };
      in
      {
        packages.default = conjure;
        packages.conjure = conjure;

        devShells.default = pkgs.mkShell {
          packages = with pkgs; [
            clojure
            openjdk27_headless
            clojure-lsp
            cljfmt
            just
          ];
        };
      }
    );
}
