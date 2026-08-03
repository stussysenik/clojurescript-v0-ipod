(ns app.db
  (:require [reagent.core :as r]))

;; The single source of truth for the application
(defonce app-state
  (r/atom
   {:active-tab :editor
    :code ";; Load a preset or write your own ClojureScript here!\n;; Call (set-color! \"neon-cyan\") or write a custom screen draw fn!\n\n(defn pulse [ctx w h t]\n  ;; Clear screen with slate\n  (set! (.-fillStyle ctx) \"#0c0f1d\")\n  (.fillRect ctx 0 0 w h)\n  \n  ;; Draw grid lines\n  (set! (.-strokeStyle ctx) \"rgba(0, 242, 254, 0.15)\")\n  (set! (.-lineWidth ctx) 1)\n  (let [grid 30\n        offset (mod (int (/ t 30)) grid)]\n    (dotimes [x (int (/ w grid))]\n      (.beginPath ctx)\n      (.moveTo ctx (+ (* x grid) offset) 0)\n      (.lineTo ctx (+ (* x grid) offset) h)\n      (.stroke ctx))\n    (dotimes [y (int (/ h grid))]\n      (.beginPath ctx)\n      (.moveTo ctx 0 (+ (* y grid) offset))\n      (.lineTo ctx w (+ (* y grid) offset))\n      (.stroke ctx)))\n\n  ;; Glowing pulsing orb\n  (let [r-pulse (+ 60 (* 25 (sin (/ t 200))))\n        gradient (.createRadialGradient ctx (/ w 2) (/ h 2) 5 (/ w 2) (/ h 2) r-pulse)]\n    (.addColorStop gradient 0 \"rgba(0, 242, 254, 0.9)\")\n    (.addColorStop gradient 0.4 \"rgba(255, 0, 127, 0.4)\")\n    (.addColorStop gradient 1 \"rgba(12, 15, 29, 0)\")\n    (set! (.-fillStyle ctx) gradient)\n    (.beginPath ctx)\n    (.arc ctx (/ w 2) (/ h 2) r-pulse 0 (* 2 (.-PI js/Math)))\n    (.fill ctx))\n    \n  ;; Draw some text\n  (set! (.-fillStyle ctx) \"#ffffff\")\n  (set! (.-font ctx) \"bold 16px 'Fira Code'\")\n  (set! (.-textAlign ctx) \"center\")\n  (.fillText ctx \"LISP CORE ACTIVE\" (/ w 2) (+ (/ h 2) 8)))\n\n(set-color! \"neon-cyan\")\n(set-screen-text! \"CLJS RUNNING\")\n(set-screen-effect! \"custom\")\n(set-custom-draw! pulse)\n(toggle-spin! true)"
    :repl-input ""
    :repl-logs [{:type :success :text "=== Welcome to ClojureScript iPod REPL ==="}
                {:type :success :text "Evaluate ClojureScript expressions to program the 3D iPod!"}
                {:type :info :text "Try: (set-color! \"neon-pink\") or (toggle-spin! false)"}]
    :ipod-state {:color "classic"
                 :spinning true
                 :rotation-speed 0.004
                 :screen-text "ClojureScript iPod"
                 :screen-effect "visualizer"
                 :battery 85
                 :playing true
                 :song-time 72}
    :custom-draw-fn nil}))

(defonce interaction-state
  (atom {:is-dragging false
         :last-angle 0}))

(defonce three-refs
  (atom nil))

(defonce matrix-columns
  (atom (vec (repeatedly 32 (fn [] {:y (js/Math.random) :speed (+ 0.05 (js/Math.random) 0.05)})))))

;; Shared Offscreen Canvas for drawing the iPod OS Screen texture
(defonce screen-canvas
  (let [canvas (js/document.createElement "canvas")]
    (set! (.-width canvas) 512)
    (set! (.-height canvas) 384)
    canvas))

(defonce screen-ctx
  (.getContext screen-canvas "2d"))
