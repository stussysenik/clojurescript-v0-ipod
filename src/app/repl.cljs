(ns app.repl
  (:require [sci.core :as sci]
            [app.db :refer [app-state]]
            [app.events :refer [dispatch!]]))

(defn set-color! [c]
  (if (#{"classic" "black" "neon-cyan" "neon-pink" "gold"} c)
    (do
      (dispatch! [:set-color! c])
      (str "Body color updated to: " c))
    (str "Unknown color: " c ". Choose from: classic, black, neon-cyan, neon-pink, gold.")))

(defn toggle-spin! [b]
  (dispatch! [:toggle-spin! (boolean b)])
  (str "Auto-spinning: " (boolean b)))

(defn set-screen-text! [t]
  (dispatch! [:set-screen-text! t])
  (str "Screen header updated."))

(defn set-screen-effect! [e]
  (if (#{"visualizer" "matrix" "custom" "none"} e)
    (do
      (dispatch! [:set-screen-effect! e])
      (str "Screen effect set to: " e))
    (str "Unknown effect: " e ". Choose from: visualizer, matrix, custom, none.")))

(defn set-custom-draw! [f]
  (if (fn? f)
    (do
      (dispatch! [:set-custom-draw! f])
      "Custom draw function registered successfully.")
    "Error: argument must be a function of [ctx width height time]."))

(defn log! [& args]
  (let [msg (apply str args)]
    (dispatch! [:log! msg])
    msg))

(defn get-state []
  (:ipod-state @app-state))

;; SCI Context with bindings for the user to evaluate
(def sci-ctx
  (sci/init
   {:bindings {'set-color! set-color!
               'toggle-spin! toggle-spin!
               'set-screen-text! set-screen-text!
               'set-screen-effect! set-screen-effect!
               'set-custom-draw! set-custom-draw!
               'log! log!
               'println log!
               'get-state get-state
               'sin js/Math.sin
               'cos js/Math.cos
               'tan js/Math.tan
               'random js/Math.random
               'pi js/Math.PI}}))

(defn eval-code-string! [code-str]
  (when-not (empty? (.trim code-str))
    (dispatch! [:log-input code-str])
    (try
      (let [result (sci/eval-string sci-ctx code-str)]
        (dispatch! [:log-success (if (nil? result) "nil" (str result))])
        ;; Show brief floating indicator that evaluation happened
        (let [ind (js/document.getElementById "eval-indicator")]
          (when ind
            (.add (.-classList ind) "show")
            (js/setTimeout #(.remove (.-classList ind) "show") 1000)))
        result)
      (catch :default e
        (dispatch! [:log-error (.-message e)])
        e))))
