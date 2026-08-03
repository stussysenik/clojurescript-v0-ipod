(ns app.views
  (:require [reagent.core :as r]
            [app.db :refer [app-state]]
            [app.events :refer [dispatch!]]
            [app.repl :refer [eval-code-string!]]
            [app.three :refer [init-three-scene! destroy-three-scene!]]
            [app.draw :refer [format-time]]))

(defn header []
  [:header
   [:div.logo-container
    [:div.logo-badge "CLJS"]
    [:h1.logo-text "v0-iPod <span>REPL</span>"]]
   [:div.header-status
    [:span "Browser Interpreter: SCI (Active)"]
    [:div.status-dot]]])

(defn editor-tab []
  (let [state @app-state]
    [:div.code-section
     [:div.section-header
      [:span "source.cljs"]
      [:button.eval-btn
       {:on-click #(eval-code-string! (:code state))}
       "Evaluate Code (⌘+Enter)"]]
     [:div.editor-wrapper
      [:div.line-numbers
       (doall
        (for [i (range 1 25)]
          ^{:key i} [:div i]))]
      [:textarea.code-textarea
       {:value (:code state)
        :spell-check false
        :on-keydown (fn [^js e]
                      (when (and (= (.-key e) "Enter") (or (.-metaKey e) (.-ctrlKey e)))
                        (.preventDefault e)
                        (eval-code-string! (:code @app-state))))
        :on-change #(dispatch! [:set-code (-> % .-target .-value)])}]]
     [:div#eval-indicator.run-indicator "EVAL SUCCESS"]]))

(defn preset-card [name desc code]
  [:div.preset-card
   {:on-click (fn []
                (dispatch! [:set-code code])
                (dispatch! [:set-active-tab :editor]))}
   [:div.preset-name name]
   [:div.preset-desc desc]])

(defn docs-tab []
  [:div.docs-section
   [:h3 "Lisp-iPod Controls API"]
   [:p "Use the following ClojureScript functions in the editor or REPL:"]
   
   [:div.doc-func
    [:div.doc-func-name "(set-color! color-string)"]
    [:div.doc-func-desc "Change iPod body metal. Options: \"classic\", \"black\", \"neon-cyan\", \"neon-pink\", \"gold\"."]]
   
   [:div.doc-func
    [:div.doc-func-name "(toggle-spin! boolean)"]
    [:div.doc-func-desc "Enable or disable automatic 3D rotation of the iPod in space."]]
   
   [:div.doc-func
    [:div.doc-func-name "(set-screen-text! string)"]
    [:div.doc-func-desc "Change the text shown on the status bar header."]]
   
   [:div.doc-func
    [:div.doc-func-name "(set-screen-effect! string)"]
    [:div.doc-func-desc "Change screen mode. Options: \"visualizer\", \"matrix\", \"custom\", \"none\"."]]
   
   [:div.doc-func
    [:div.doc-func-name "(set-custom-draw! draw-fn)"]
    [:div.doc-func-desc "Pass a function [ctx w h t] to paint custom canvas designs onto the 3D screen."]]

   [:div.doc-func
    [:div.doc-func-name "(log! string)"]
    [:div.doc-func-desc "Prints messages to the REPL output console."]]

   [:h3 "Preset Playgrounds"]
   [:p "Click any card to load the preset ClojureScript into the editor:"]
   
   [:div.preset-grid
    [preset-card "Rave Screen" "Neon orbiting particles painting to screen"
     "(defn rave [ctx w h t]\n  (set! (.-fillStyle ctx) \"rgba(10, 5, 24, 0.2)\")\n  (.fillRect ctx 0 0 w h)\n  (dotimes [i 12]\n    (let [angle (+ (/ t 800) (* i (/ (* 2 (.-PI js/Math)) 12)))\n          r (+ 50 (* 30 (sin (+ (/ t 250) i))))\n          cx (+ (/ w 2) (* (cos angle) r))\n          cy (+ (/ h 2) (* (sin angle) r))]\n      (set! (.-fillStyle ctx) (if (even? i) \"#00f2fe\" \"#ff007f\"))\n      (.beginPath ctx)\n      (.arc ctx cx cy 9 0 (* 2 (.-PI js/Math)))\n      (.fill ctx)))\n  (set! (.-fillStyle ctx) \"#ffffff\")\n  (set! (.-font ctx) \"bold 16px monospace\")\n  (.fillText ctx \"NEON RAVE\" 30 70))\n\n(set-color! \"neon-pink\")\n(set-screen-effect! \"custom\")\n(set-custom-draw! rave)\n(toggle-spin! true)"]
    
    [preset-card "Matrix Digital" "Terminal-style code streams"
     ";; Setup Matrix screen effect and stop rotation\n(set-color! \"black\")\n(set-screen-text! \"DEEP DECRYPT...\")\n(set-screen-effect! \"matrix\")\n(toggle-spin! false)"]
    
    [preset-card "Lisp Sinewave" "Pulsing sine frequencies drawn to screen"
     "(defn sinewave [ctx w h t]\n  (set! (.-fillStyle ctx) \"#090d16\")\n  (.fillRect ctx 0 0 w h)\n  \n  (set! (.-strokeStyle ctx) \"#00f2fe\")\n  (set! (.-lineWidth ctx) 3)\n  (.beginPath ctx)\n  (dotimes [x w]\n    (let [y (+ (/ h 2) (* 60 (sin (+ (/ t 120) (/ x 30)))))]\n      (if (= x 0)\n        (.moveTo ctx x y)\n        (.lineTo ctx x y))))\n  (.stroke ctx)\n  \n  (set! (.-strokeStyle ctx) \"#ff007f\")\n  (set! (.-lineWidth ctx) 2)\n  (.beginPath ctx)\n  (dotimes [x w]\n    (let [y (+ (/ h 2) (* 40 (cos (+ (/ t 180) (/ x 20)))))]\n      (if (= x 0)\n        (.moveTo ctx x y)\n        (.lineTo ctx x y))))\n  (.stroke ctx))\n\n(set-color! \"classic\")\n(set-screen-effect! \"custom\")\n(set-custom-draw! sinewave)"]
    
    [preset-card "Gold Standard" "Vintage iPod styling"
     "(set-color! \"gold\")\n(set-screen-text! \"VINTAGE GOLD\")\n(set-screen-effect! \"visualizer\")\n(toggle-spin! true)"]]])

(defn repl-logs-list []
  (let [scroll-node (atom nil)]
    (r/create-class
     {:component-did-update
      (fn [this]
        (when-let [node @scroll-node]
          (set! (.-scrollTop node) (.-scrollHeight node))))
      :reagent-render
      (fn []
        (let [logs (:repl-logs @app-state)]
          [:div.repl-output
           {:ref #(reset! scroll-node %)}
           (doall
            (for [[idx log-item] (map-indexed vector logs)]
              ^{:key idx}
              [:div.repl-log {:class (name (:type log-item))}
               (:text log-item)]))]))})))

(defn repl-console []
  (let [state @app-state]
    [:div.repl-section
     [repl-logs-list]
     [:div.repl-input-container
      [:span.repl-prompt "cljs=>"]
      [:input.repl-input
       {:type "text"
        :value (:repl-input state)
        :spell-check false
        :placeholder "Type ClojureScript here (e.g. (+ 1 2)) and hit Enter"
        :on-change #(dispatch! [:set-repl-input (-> % .-target .-value)])
        :on-key-down (fn [e]
                       (when (= (.-key e) "Enter")
                         (let [input (:repl-input @app-state)]
                           (dispatch! [:set-repl-input ""])
                           (eval-code-string! input))))}]]]))

(defn hud-overlay []
  (let [ipod-st (:ipod-state @app-state)]
    [:div.hud-overlay
     [:div.hud-card
      [:div.hud-title "iPod Casing"]
      [:div.hud-value (clojure.string/upper-case (:color ipod-st))]]
     [:div.hud-card
      [:div.hud-title "Active Screen Screen"]
      [:div.hud-value (clojure.string/upper-case (:screen-effect ipod-st))]]
     [:div.hud-card
      [:div.hud-title "Battery State"]
      [:div.hud-value (str (:battery ipod-st) "% " (if (>= (:battery ipod-st) 80) "⚡" ""))]]
     [:div.hud-card
      [:div.hud-title "Playback Seek"]
      [:div.hud-value (format-time (:song-time ipod-st))]]]))

(defn canvas-container []
  (let [node-ref (atom nil)]
    (r/create-class
     {:component-did-mount
      (fn [this]
        (when-let [node @node-ref]
          (init-three-scene! node)))
      :component-will-unmount
      (fn [this]
        (destroy-three-scene!))
      :reagent-render
      (fn []
        [:div.canvas-container {:ref #(reset! node-ref %)}])})))

(defn main-layout []
  (let [state @app-state]
    [:div {:style {:display "flex" :flex-direction "column" :height "100vh"}}
     [header]
     [:main
      ;; Left Panel: Code & Logs
      [:div.editor-panel
       [:div.panel-tabs
        [:button.tab-btn
         {:class (when (= (:active-tab state) :editor) "active")
          :on-click #(dispatch! [:set-active-tab :editor])}
         "Source Editor"]
        [:button.tab-btn
         {:class (when (= (:active-tab state) :docs) "active")
          :on-click #(dispatch! [:set-active-tab :docs])}
         "Interactive API Docs"]]
       
       (if (= (:active-tab state) :editor)
         [editor-tab]
         [docs-tab])
       
       [repl-console]]
      
      ;; Right Panel: 3D Visualization
      [:div.visualizer-panel
       [canvas-container]
       [hud-overlay]
       ;; Extra hint buttons for the user
       [:div.viz-controls
        [:button.icon-btn {:title "Toggle Spin" :on-click #(dispatch! [:toggle-spin! (not (:spinning (:ipod-state state)))])} "↻"]
        [:button.icon-btn {:title "Toggle Play/Pause" :on-click #(dispatch! [:toggle-play!])} "⏯"]
        ;; Note: Reset view accesses three-refs directly, which is okay for this simple one-off
        [:button.icon-btn {:title "Reset View" :on-click #(when-let [r @app.db/three-refs] (.reset (:controls r)))} "⌂"]]]]]))
