(ns app.core
  (:require [reagent.dom :as rdom]
            [app.views :refer [main-layout]]))

;; =============================================================================
;; Application Entrypoint
;; =============================================================================

(defn init []
  (js/console.log "Starting ClojureScript v0-iPod REPL...")
  (let [el (js/document.getElementById "app")]
    (when el
      (rdom/render [main-layout] el))))

(defn after-load []
  (js/console.log "Code hot-reloaded! Redrawing...")
  (init))
