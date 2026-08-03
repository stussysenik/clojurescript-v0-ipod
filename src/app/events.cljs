(ns app.events
  (:require [app.db :refer [app-state interaction-state matrix-columns]]))

(defn dispatch! [[event-id & args]]
  (case event-id
    :set-active-tab
    (let [[tab-id] args]
      (swap! app-state assoc :active-tab tab-id))

    :set-code
    (let [[code-str] args]
      (swap! app-state assoc :code code-str))
      
    :set-repl-input
    (let [[input-str] args]
      (swap! app-state assoc :repl-input input-str))
      
    :log!
    (let [[msg] args]
      (swap! app-state update :repl-logs conj {:type :info :text msg}))

    :log-input
    (let [[msg] args]
      (swap! app-state update :repl-logs conj {:type :input :text msg}))

    :log-success
    (let [[msg] args]
      (swap! app-state update :repl-logs conj {:type :success :text msg}))
      
    :log-error
    (let [[msg] args]
      (swap! app-state update :repl-logs conj {:type :error :text msg}))

    :set-color!
    (let [[c] args]
      (swap! app-state assoc-in [:ipod-state :color] c))

    :toggle-spin!
    (let [[b] args]
      (swap! app-state assoc-in [:ipod-state :spinning] (boolean b)))
      
    :toggle-play!
    (let []
      (swap! app-state update-in [:ipod-state :playing] not))

    :set-screen-text!
    (let [[t] args]
      (swap! app-state assoc-in [:ipod-state :screen-text] (str t)))

    :set-screen-effect!
    (let [[e] args]
      (swap! app-state assoc-in [:ipod-state :screen-effect] e))

    :set-custom-draw!
    (let [[f] args]
      (swap! app-state assoc :custom-draw-fn f))
      
    :clear-custom-draw!
    (let []
      (swap! app-state assoc :custom-draw-fn nil)
      (swap! app-state assoc-in [:ipod-state :screen-effect] "visualizer"))

    :seek-song!
    (let [[delta] args
          seek-delta (* delta 25)]
      (swap! app-state update-in [:ipod-state :song-time]
             (fn [t] (max 0 (min 240 (+ t seek-delta))))))
             
    :tick-song!
    (let []
      (swap! app-state update-in [:ipod-state :song-time]
             (fn [st] (if (< st 240) (+ st 0.016) 0))))
             
    :drain-battery!
    (let [[amount] args]
      (swap! app-state update-in [:ipod-state :battery]
             (fn [b] (max 5 (- b amount)))))
             
    :charge-battery!
    (let [[amount] args]
      (swap! app-state update-in [:ipod-state :battery]
             (fn [b] (min 100 (+ b amount)))))

    :set-interaction-dragging!
    (let [[dragging? angle] args]
      (swap! interaction-state assoc :is-dragging dragging? :last-angle (or angle 0)))
      
    :update-interaction-angle!
    (let [[angle] args]
      (swap! interaction-state assoc :last-angle angle))
      
    :update-matrix-column!
    (let [[idx new-y] args]
      (swap! matrix-columns assoc-in [idx :y] new-y))

    ;; Default
    (js/console.warn "Unhandled intent:" event-id)))
