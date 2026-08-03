(ns app.draw
  (:require [app.db :refer [matrix-columns]]
            [app.events :refer [dispatch!]]))

(defn format-time [seconds]
  (let [m (quot (int seconds) 60)
        s (rem (int seconds) 60)]
    (str m ":" (if (< s 10) (str "0" s) s))))

(defn draw-matrix! [ctx w h t]
  (set! (.-fillStyle ctx) "rgba(0, 0, 0, 0.12)")
  (.fillRect ctx 0 0 w h)
  
  (set! (.-font ctx) "13px monospace")
  (set! (.-fillStyle ctx) "#00ffcc")
  
  (let [chars ["(" ")" "+" "-" "*" "/" "λ" "d" "e" "f" "n" "s" "t" "a" "t" "e" "1" "0" "x" "y"]
        cols @matrix-columns]
    (dotimes [i (count cols)]
      (let [col (nth cols i)
            x (* i 16)
            y (* (:y col) h)
            char (rand-nth chars)]
        (.fillText ctx char x y)
        (let [new-y (if (> y (+ h 20)) 0 (+ (:y col) (:speed col)))]
          (dispatch! [:update-matrix-column! i new-y]))))))

(defn draw-os-screen! [ctx w h t state custom-draw]
  (let [ipod-st (:ipod-state state)
        effect (:screen-effect ipod-st)
        battery (:battery ipod-st)
        playing (:playing ipod-st)
        song-time (:song-time ipod-st)]
    
    ;; 1. If not custom, draw standard background
    (when-not (= effect "custom")
      (set! (.-fillStyle ctx) "#111827")
      (.fillRect ctx 0 0 w h))
    
    ;; 2. Render Screen Contents based on effect
    (cond
      (= effect "matrix")
      (draw-matrix! ctx w h t)
      
      (= effect "custom")
      (when custom-draw
        (try
          (custom-draw ctx w h t)
          (catch :default e
            ;; Dispatch an error and clear custom draw to prevent crash loops
            (dispatch! [:log-error (str "Custom draw loop crashed: " (.-message e))])
            (dispatch! [:clear-custom-draw!]))))
      
      :else ; "visualizer"
      (do
        ;; Draw rotating album vinyl art
        (let [cx 100 cy 210]
          (.save ctx)
          (.translate ctx cx cy)
          (when playing
            (.rotate ctx (/ t 400)))
          
          ;; Outer vinyl body
          (set! (.-fillStyle ctx) "#1f2937")
          (.beginPath ctx)
          (.arc ctx 0 0 70 0 (* 2 (.-PI js/Math)))
          (.fill ctx)
          
          ;; Grooves
          (set! (.-strokeStyle ctx) "#374151")
          (set! (.-lineWidth ctx) 1.5)
          (doseq [r [60 50 40 30]]
            (.beginPath ctx)
            (.arc ctx 0 0 r 0 (* 2 (.-PI js/Math)))
            (.stroke ctx))
          
          ;; Inner label
          (set! (.-fillStyle ctx) "#ff007f")
          (.beginPath ctx)
          (.arc ctx 0 0 20 0 (* 2 (.-PI js/Math)))
          (.fill ctx)
          
          ;; Spindle hole
          (set! (.-fillStyle ctx) "#111827")
          (.beginPath ctx)
          (.arc ctx 0 0 5 0 (* 2 (.-PI js/Math)))
          (.fill ctx)
          
          (.restore ctx))
        
        ;; Draw song text on the right
        (set! (.-textAlign ctx) "left")
        (set! (.-fillStyle ctx) "#ffffff")
        (set! (.-font ctx) "bold 20px 'Inter'")
        (.fillText ctx "Lisp-iPod.cljs" 200 170)
        
        (set! (.-fillStyle ctx) "#9ca3af")
        (set! (.-font ctx) "500 14px 'Inter'")
        (.fillText ctx "ClojureScript Artist" 200 195)
        (.fillText ctx "Evaluating Futures..." 200 215)
        
        ;; Ratings stars
        (set! (.-fillStyle ctx) "#00f2fe")
        (set! (.-font ctx) "16px 'Inter'")
        (.fillText ctx "★ ★ ★ ★ ★" 200 245)
        
        ;; Draw playback seek bar
        (let [bx 30
              by 300
              bw (- w 60)
              bh 8
              duration 240
              pct (/ song-time duration)]
          ;; Background bar
          (set! (.-fillStyle ctx) "#374151")
          (.fillRect ctx bx by bw bh)
          ;; Filled track
          (set! (.-fillStyle ctx) "#00f2fe")
          (.fillRect ctx bx by (* bw pct) bh)
          ;; Knob
          (.beginPath ctx)
          (.arc ctx (+ bx (* bw pct)) (+ by (/ bh 2)) 7 0 (* 2 (.-PI js/Math)))
          (.fill ctx)
          
          ;; Timestamps
          (set! (.-fillStyle ctx) "#9ca3af")
          (set! (.-font ctx) "12px 'Fira Code'")
          (set! (.-textAlign ctx) "left")
          (.fillText ctx (format-time song-time) bx (+ by 25))
          (set! (.-textAlign ctx) "right")
          (.fillText ctx (str "-" (format-time (- duration song-time))) (+ bx bw) (+ by 25)))
        
        ;; Draw bottom spectrum bars
        (set! (.-fillStyle ctx) "rgba(0, 242, 254, 0.4)")
        (dotimes [i 14]
          (let [bar-w 8
                bar-spacing 6
                bx (+ 200 (* i (+ bar-w bar-spacing)))
                h-val (+ 15 (* 20 (js/Math.sin (+ (/ t 80) i))) (rand-int 8))
                h-clamped (max 5 h-val)]
            (set! (.-fillStyle ctx) (if (even? i) "#00f2fe" "#ff007f"))
            (.fillRect ctx bx (- 140 h-clamped) bar-w h-clamped)))))

    ;; 3. Header Status Bar (Persistent on top of everything)
    (set! (.-fillStyle ctx) "rgba(24, 24, 37, 0.85)")
    (.fillRect ctx 0 0 w 40)
    (set! (.-strokeStyle ctx) "rgba(255, 255, 255, 0.1)")
    (set! (.-lineWidth ctx) 1)
    (.beginPath ctx)
    (.moveTo ctx 0 40)
    (.lineTo ctx w 40)
    (.stroke ctx)
    
    ;; Header text and indicators
    (set! (.-fillStyle ctx) "#e2e8f0")
    (set! (.-font ctx) "600 13px 'Inter'")
    (set! (.-textAlign ctx) "center")
    (.fillText ctx (:screen-text ipod-st) (/ w 2) 25)
    
    ;; Play/Pause status indicator
    (set! (.-textAlign ctx) "left")
    (.fillText ctx (if (and playing (= effect "visualizer")) "▶" "‖") 20 25)
    
    ;; Battery representation
    (let [bat-x (- w 55)
          bat-y 14
          bat-w 30
          bat-h 14
          charge-w (* (- bat-w 4) (/ battery 100))]
      (set! (.-strokeStyle ctx) "#94a3b8")
      (.strokeRect ctx bat-x bat-y bat-w bat-h)
      ;; Cap
      (set! (.-fillStyle ctx) "#94a3b8")
      (.fillRect ctx (+ bat-x bat-w) (+ bat-y 4) 2 6)
      ;; Charge
      (set! (.-fillStyle ctx) (cond (< battery 25) "#ef4444" (< battery 50) "#f59e0b" :else "#10b981"))
      (.fillRect ctx (+ bat-x 2) (+ bat-y 2) charge-w (- bat-h 4)))))
