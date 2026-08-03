(ns app.core
  (:require [reagent.core :as r]
            [reagent.dom :as rdom]
            [sci.core :as sci]
            ["three" :as three]
            ["three/examples/jsm/controls/OrbitControls.js" :refer [OrbitControls]]))

;; =============================================================================
;; 1. Application State & Core Atoms
;; =============================================================================

(defonce app-state
  (r/atom
   {:active-tab :editor
    :code ";; Load a preset or write your own ClojureScript here!
;; Call (set-color! \"neon-cyan\") or write a custom screen draw fn!

(defn pulse [ctx w h t]
  ;; Clear screen with slate
  (set! (.-fillStyle ctx) \"#0c0f1d\")
  (.fillRect ctx 0 0 w h)
  
  ;; Draw grid lines
  (set! (.-strokeStyle ctx) \"rgba(0, 242, 254, 0.15)\")
  (set! (.-lineWidth ctx) 1)
  (let [grid 30
        offset (mod (int (/ t 30)) grid)]
    (dotimes [x (int (/ w grid))]
      (.beginPath ctx)
      (.moveTo ctx (+ (* x grid) offset) 0)
      (.lineTo ctx (+ (* x grid) offset) h)
      (.stroke ctx))
    (dotimes [y (int (/ h grid))]
      (.beginPath ctx)
      (.moveTo ctx 0 (+ (* y grid) offset))
      (.lineTo ctx w (+ (* y grid) offset))
      (.stroke ctx)))

  ;; Glowing pulsing orb
  (let [r-pulse (+ 60 (* 25 (sin (/ t 200))))
        gradient (.createRadialGradient ctx (/ w 2) (/ h 2) 5 (/ w 2) (/ h 2) r-pulse)]
    (.addColorStop gradient 0 \"rgba(0, 242, 254, 0.9)\")
    (.addColorStop gradient 0.4 \"rgba(255, 0, 127, 0.4)\")
    (.addColorStop gradient 1 \"rgba(12, 15, 29, 0)\")
    (set! (.-fillStyle ctx) gradient)
    (.beginPath ctx)
    (.arc ctx (/ w 2) (/ h 2) r-pulse 0 (* 2 (.-PI js/Math)))
    (.fill ctx))
    
  ;; Draw some text
  (set! (.-fillStyle ctx) \"#ffffff\")
  (set! (.-font ctx) \"bold 16px 'Fira Code'\")
  (set! (.-textAlign ctx) \"center\")
  (.fillText ctx \"LISP CORE ACTIVE\" (/ w 2) (+ (/ h 2) 8)))

(set-color! \"neon-cyan\")
(set-screen-text! \"CLJS RUNNING\")
(set-screen-effect! \"custom\")
(set-custom-draw! pulse)
(toggle-spin! true)"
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

;; Offscreen Canvas for drawing the iPod OS Screen texture
(defonce screen-canvas
  (let [canvas (js/document.createElement "canvas")]
    (set! (.-width canvas) 512)
    (set! (.-height canvas) 384)
    canvas))

(defonce screen-ctx
  (.getContext screen-canvas "2d"))

;; =============================================================================
;; 2. REPL API & Interpreter (SCI)
;; =============================================================================

(defn set-color! [c]
  (if (#{"classic" "black" "neon-cyan" "neon-pink" "gold"} c)
    (do
      (swap! app-state assoc-in [:ipod-state :color] c)
      (str "Body color updated to: " c))
    (str "Unknown color: " c ". Choose from: classic, black, neon-cyan, neon-pink, gold.")))

(defn toggle-spin! [b]
  (swap! app-state assoc-in [:ipod-state :spinning] (boolean b))
  (str "Auto-spinning: " (boolean b)))

(defn set-screen-text! [t]
  (swap! app-state assoc-in [:ipod-state :screen-text] (str t))
  (str "Screen header updated."))

(defn set-screen-effect! [e]
  (if (#{"visualizer" "matrix" "custom" "none"} e)
    (do
      (swap! app-state assoc-in [:ipod-state :screen-effect] e)
      (str "Screen effect set to: " e))
    (str "Unknown effect: " e ". Choose from: visualizer, matrix, custom, none.")))

(defn set-custom-draw! [f]
  (if (fn? f)
    (do
      (swap! app-state assoc :custom-draw-fn f)
      "Custom draw function registered successfully.")
    "Error: argument must be a function of [ctx width height time]."))

(defn log! [& args]
  (let [msg (apply str args)]
    (swap! app-state update :repl-logs conj {:type :info :text msg})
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
    (swap! app-state update :repl-logs conj {:type :input :text code-str})
    (try
      (let [result (sci/eval-string sci-ctx code-str)]
        (swap! app-state update :repl-logs conj {:type :success :text (if (nil? result) "nil" (str result))})
        ;; Show brief floating indicator that evaluation happened
        (let [ind (js/document.getElementById "eval-indicator")]
          (when ind
            (.add (.-classList ind) "show")
            (js/setTimeout #(.remove (.-classList ind) "show") 1000)))
        result)
      (catch :default e
        (swap! app-state update :repl-logs conj {:type :error :text (.-message e)})
        e))))

;; =============================================================================
;; 3. Matrix Rain Logic (Stateful simulation helper)
;; =============================================================================

(defonce matrix-columns
  (atom (vec (repeatedly 32 (fn [] {:y (js/Math.random) :speed (+ 0.05 (js/Math.random) 0.05)})))))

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
        (swap! matrix-columns assoc-in [i :y]
               (if (> y (+ h 20))
                 0
                 (+ (:y col) (:speed col))))))))

;; =============================================================================
;; 4. 2D iPod Screen Rendering Loop
;; =============================================================================

(defn format-time [seconds]
  (let [m (quot (int seconds) 60)
        s (rem (int seconds) 60)]
    (str m ":" (if (< s 10) (str "0" s) s))))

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
            ;; Print error to REPL logs and clear draw fn to prevent crash loops
            (swap! app-state assoc :custom-draw-fn nil)
            (swap! app-state assoc-in [:ipod-state :screen-effect] "visualizer")
            (swap! app-state update :repl-logs conj
                   {:type :error :text (str "Custom draw loop crashed: " (.-message e))}))))
      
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

;; =============================================================================
;; 5. Three.js iPod 3D Model Building
;; =============================================================================

(defn get-color-hex [color-name]
  (case color-name
    "classic" 0xe2e8f0
    "black" 0x1e293b
    "neon-cyan" 0x06b6d4
    "neon-pink" 0xdb2777
    "gold" 0xd97706
    0xe2e8f0))

(defn create-3d-ipod [screen-tex-canvas]
  (let [ipod-group (three/Group.)
        width 3.4
        height 5.6
        radius 0.4
        shape (three/Shape.)]
    
    ;; Rounded rectangle extrusion path
    (.moveTo shape (- (/ width 2) radius) (- (/ height 2)))
    (.lineTo shape (- (/ width 2) radius) (- (/ height 2)))
    (.quadraticCurveTo shape (/ width 2) (- (/ height 2)) (/ width 2) (+ (- (/ height 2)) radius))
    (.lineTo shape (/ width 2) (- (/ height 2) radius))
    (.quadraticCurveTo shape (/ width 2) (/ height 2) (- (/ width 2) radius) (/ height 2))
    (.lineTo shape (- (- (/ width 2)) radius) (/ height 2))
    (.quadraticCurveTo shape (- (/ width 2)) (/ height 2) (- (/ width 2)) (- (/ height 2) radius))
    (.lineTo shape (- (/ width 2)) (+ (- (/ height 2)) radius))
    (.quadraticCurveTo shape (- (/ width 2)) (- (/ height 2)) (- (/ width 2) radius) (- (/ height 2)))
    
    (let [front-geom (three/ExtrudeGeometry.
                      shape
                      #js {:depth 0.2
                           :bevelEnabled true
                           :bevelSegments 4
                           :steps 1
                           :bevelSize 0.05
                           :bevelThickness 0.05})
          front-mat (three/MeshStandardMaterial.
                     #js {:color (get-color-hex "classic")
                          :roughness 0.25
                          :metalness 0.6})
          front-mesh (three/Mesh. front-geom front-mat)
          
          ;; Back Case (Shiny Chrome Metallic)
          back-geom (three/ExtrudeGeometry.
                     shape
                     #js {:depth 0.1
                          :bevelEnabled true
                          :bevelSegments 4
                          :steps 1
                          :bevelSize 0.04
                          :bevelThickness 0.04})
          back-mat (three/MeshStandardMaterial.
                    #js {:color 0xcccccc
                         :roughness 0.08
                         :metalness 0.95})
          back-mesh (three/Mesh. back-geom back-mat)]
      
      (set! (.-z (.-position back-mesh)) -0.12)
      (.add ipod-group front-mesh)
      (.add ipod-group back-mesh)
      
      ;; Digital Display Screen
      (let [screen-geom (three/PlaneGeometry. 2.6 1.9)
            screen-tex (three/CanvasTexture. screen-tex-canvas)
            screen-mat (three/MeshBasicMaterial. #js {:map screen-tex})
            screen-mesh (three/Mesh. screen-geom screen-mat)]
        (set! (.-y (.-position screen-mesh)) 1.2)
        (set! (.-z (.-position screen-mesh)) 0.21)
        (.add ipod-group screen-mesh)
        
        ;; Click Wheel Texture Canvas
        (let [wheel-canvas (js/document.createElement "canvas")]
          (set! (.-width wheel-canvas) 256)
          (set! (.-height wheel-canvas) 256)
          (let [wctx (.getContext wheel-canvas "2d")]
            ;; Draw base wheel
            (set! (.-fillStyle wctx) "#1e293b")
            (.beginPath wctx)
            (.arc wctx 128 128 120 0 (* 2 (.-PI js/Math)))
            (.fill wctx)
            
            ;; Cutout
            (set! (.-fillStyle wctx) "#0f172a")
            (.beginPath wctx)
            (.arc wctx 128 128 40 0 (* 2 (.-PI js/Math)))
            (.fill wctx)
            
            ;; Markings
            (set! (.-fillStyle wctx) "#94a3b8")
            (set! (.-font wctx) "bold 16px 'Inter'")
            (set! (.-textAlign wctx) "center")
            (set! (.-textBaseline wctx) "middle")
            (.fillText wctx "MENU" 128 35)
            (.fillText wctx "▶||" 128 220)
            (.fillText wctx "▶▶|" 220 128)
            (.fillText wctx "|◀◀" 35 128))
          
          (let [wheel-geom (three/RingGeometry. 0.45 1.15 64)
                wheel-tex (three/CanvasTexture. wheel-canvas)
                wheel-mat (three/MeshStandardMaterial. #js {:map wheel-tex
                                                            :roughness 0.7
                                                            :metalness 0.1})
                wheel-mesh (three/Mesh. wheel-geom wheel-mat)]
            (set! (.-y (.-position wheel-mesh)) -1.2)
            (set! (.-z (.-position wheel-mesh)) 0.21)
            (.add ipod-group wheel-mesh)
            
            ;; Center Select Button
            (let [btn-geom (three/CircleGeometry. 0.4 32)
                  btn-mat (three/MeshStandardMaterial. #js {:color 0x334155
                                                            :roughness 0.6
                                                            :metalness 0.2})
                  btn-mesh (three/Mesh. btn-geom btn-mat)]
              (set! (.-y (.-position btn-mesh)) -1.2)
              (set! (.-z (.-position btn-mesh)) 0.22)
              (.add ipod-group btn-mesh)
              
              ;; Return ref list
              {:group ipod-group
               :body-mat front-mat
               :screen-tex screen-tex
               :wheel-mesh wheel-mesh
               :center-btn btn-mesh})))))))

;; =============================================================================
;; 6. Interaction & Drag Handlers on click wheel
;; =============================================================================

(defn handle-wheel-drag! [delta]
  ;; Seek current track time by delta seconds
  (let [seek-delta (* delta 25)]
    (swap! app-state update-in [:ipod-state :song-time]
           (fn [t]
             (let [new-t (+ t seek-delta)]
               (max 0 (min 240 new-t)))))))

(defn get-wheel-angle [point ipod-group]
  (let [local-pt (.worldToLocal ^js ipod-group (.clone ^js point))
        dx (.-x ^js local-pt)
        dy (- (.-y ^js local-pt) -1.2)]
    (js/Math.atan2 dy dx)))

;; =============================================================================
;; 7. Three.js Canvas mounting and lifecycle
;; =============================================================================

(defn init-three-scene! [container]
  (let [width (.-clientWidth container)
        height (.-clientHeight container)
        scene (three/Scene.)
        camera (three/PerspectiveCamera. 42 (/ width height) 0.1 100)
        renderer (three/WebGLRenderer. #js {:antialias true :alpha true})
        raycaster (three/Raycaster.)
        mouse (three/Vector2.)
        
        ;; Set camera pos
        _ (.set (.-position camera) 0 0 8)
        
        ;; Build iPod meshes
        ipod-refs (create-3d-ipod screen-canvas)
        ipod-group (:group ipod-refs)
        
        ;; Setup Lighting
        ambient-light (three/AmbientLight. 0xffffff 0.75)
        dir-light (three/DirectionalLight. 0xffffff 0.9)
        point-light (three/PointLight. 0x00f2fe 1.5 12)]
    
    (set! (.-pixelRatio renderer) (js/Math.min (.-devicePixelRatio js/window) 2))
    (.setSize renderer width height)
    (.appendChild container (.-domElement renderer))
    
    ;; Position lights
    (.set (.-position dir-light) 5 8 5)
    (.set (.-position point-light) -3 3 4)
    
    (.add scene ambient-light)
    (.add scene dir-light)
    (.add scene point-light)
    (.add scene ipod-group)
    
    (let [controls (OrbitControls. camera (.-domElement renderer))]
      (set! (.-enableDamping controls) true)
      (set! (.-dampingFactor controls) 0.05)
      (set! (.-maxDistance controls) 12)
      (set! (.-minDistance controls) 4)
      
      (let [refs {:scene scene
                  :camera camera
                  :renderer renderer
                  :ipod-group ipod-group
                  :controls controls
                  :ipod-refs ipod-refs
                  :raycaster raycaster
                  :mouse mouse}
            clock (three/Clock.)]
        (reset! three-refs refs)
        
        ;; Interaction Listeners
        (let [canvas-dom (.-domElement renderer)
              
              on-mousedown
              (fn [e]
                (let [rect (.getBoundingClientRect canvas-dom)
                      x (/ (- (.-clientX e) (.-left rect)) (.-width rect))
                      y (/ (- (.-clientY e) (.-top rect)) (.-height rect))]
                  (.set mouse (- (* x 2) 1) (- 1 (* y 2)))
                  (.setFromCamera raycaster mouse camera)
                  (let [intersects (.intersectObjects raycaster (.toArray #js [(:wheel-mesh ipod-refs) (:center-btn ipod-refs)]))]
                    (when-not (empty? intersects)
                      ;; Disable orbit controls during iPod interaction
                      (set! (.-enabled controls) false)
                      (let [hit (first intersects)
                            mesh (.-object hit)
                            pt (.-point hit)]
                        (if (= mesh (:center-btn ipod-refs))
                          (do
                            (swap! app-state update-in [:ipod-state :playing] not)
                            (swap! app-state update-in [:ipod-state :battery]
                                   (fn [b] (max 5 (- b 5))))) ; Drain battery slightly on click
                          (let [angle (get-wheel-angle pt ipod-group)]
                            (swap! app-state assoc-in [:ipod-state :battery]
                                   (fn [b] (min 100 (+ b 1)))) ; Spin wheel to charge battery slightly
                            (reset! interaction-state {:is-dragging true :last-angle angle}))))))))
              
              on-mousemove
              (fn [e]
                (when (:is-dragging @interaction-state)
                  (let [rect (.getBoundingClientRect canvas-dom)
                        x (/ (- (.-clientX e) (.-left rect)) (.-width rect))
                        y (/ (- (.-clientY e) (.-top rect)) (.-height rect))]
                    (.set mouse (- (* x 2) 1) (- 1 (* y 2)))
                    (.setFromCamera raycaster mouse camera)
                    (let [intersects (.intersectObject raycaster (:wheel-mesh ipod-refs))]
                      (when-not (empty? intersects)
                        (let [hit (first intersects)
                              pt (.-point hit)
                              angle (get-wheel-angle pt ipod-group)
                              last-a (:last-angle @interaction-state)
                              delta (let [diff (- angle last-a)]
                                      (cond
                                        (> diff js/Math.PI) (- diff (* 2 js/Math.PI))
                                        (< diff (- js/Math.PI)) (+ diff (* 2 js/Math.PI))
                                        :else diff))]
                          (swap! interaction-state assoc :last-angle angle)
                          (handle-wheel-drag! delta)))))))
              
              on-mouseup
              (fn [e]
                (set! (.-enabled controls) true)
                (reset! interaction-state {:is-dragging false :last-angle 0}))]
          
          (.addEventListener canvas-dom "mousedown" on-mousedown)
          (.addEventListener canvas-dom "mousemove" on-mousemove)
          (.addEventListener js/window "mouseup" on-mouseup)
          
          ;; Store event cleaners
          (swap! three-refs assoc :cleanup-events
                 (fn []
                   (.removeEventListener canvas-dom "mousedown" on-mousedown)
                   (.removeEventListener canvas-dom "mousemove" on-mousemove)
                   (.removeEventListener js/window "mouseup" on-mouseup))))
        
        ;; Animation loop
        (letfn [(animate []
                  (when @three-refs
                    (js/requestAnimationFrame animate)
                    (let [t (* (.getElapsedTime clock) 1000)
                          state @app-state
                          ipod-st (:ipod-state state)
                          
                          ;; Update Body Color based on State
                          body-color (get-color-hex (:color ipod-st))
                          mat (:body-mat ipod-refs)]
                      
                      (.set (.-color mat) body-color)
                      
                      ;; Rotate if spinning enabled
                      (when (:spinning ipod-st)
                        (.rotateY ^js ipod-group (:rotation-speed ipod-st)))
                      
                      ;; Seek song progress slowly if playing
                      (when (and (:playing ipod-st) (= (:screen-effect ipod-st) "visualizer"))
                        (swap! app-state update-in [:ipod-state :song-time]
                               (fn [st] (if (< st 240) (+ st 0.016) 0))))
                      
                      ;; Slow battery discharge logic
                      (when (and (:playing ipod-st) (= 0 (mod (int t) 600)))
                        (swap! app-state update-in [:ipod-state :battery]
                               (fn [b] (max 2 (- b 1)))))
                      
                      ;; Draw simulated OS Screen texture
                      (draw-os-screen! screen-ctx 512 384 t state (:custom-draw-fn state))
                      (set! (.-needsUpdate (:screen-tex ipod-refs)) true)
                      
                      (.update controls)
                      (.render renderer scene camera))))]
          (animate))))))

(defn destroy-three-scene! []
  (when-let [refs @three-refs]
    (when-let [cleanup (:cleanup-events refs)]
      (cleanup))
    (let [renderer (:renderer refs)
          dom (.-domElement renderer)]
      (when-let [parent (.-parentNode dom)]
        (.removeChild parent dom))
      (.dispose renderer))
    (reset! three-refs nil)))

;; =============================================================================
;; 8. Reagent View Components
;; =============================================================================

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
       {:on-click #(eval-code-string! (:code @app-state))}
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
                      ;; Handle Cmd+Enter or Ctrl+Enter to evaluate
                      (when (and (= (.-key e) "Enter") (or (.-metaKey e) (.-ctrlKey e)))
                        (.preventDefault e)
                        (eval-code-string! (:code @app-state))))
        :on-change #(swap! app-state assoc :code (-> % .-target .-value))}]]
     [:div#eval-indicator.run-indicator "EVAL SUCCESS"]]))

(defn preset-card [name desc code]
  [:div.preset-card
   {:on-click #(swap! app-state assoc :code code :active-tab :editor)}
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
     "(defn rave [ctx w h t]
  (set! (.-fillStyle ctx) \"rgba(10, 5, 24, 0.2)\")
  (.fillRect ctx 0 0 w h)
  (dotimes [i 12]
    (let [angle (+ (/ t 800) (* i (/ (* 2 (.-PI js/Math)) 12)))
          r (+ 50 (* 30 (sin (+ (/ t 250) i))))
          cx (+ (/ w 2) (* (cos angle) r))
          cy (+ (/ h 2) (* (sin angle) r))]
      (set! (.-fillStyle ctx) (if (even? i) \"#00f2fe\" \"#ff007f\"))
      (.beginPath ctx)
      (.arc ctx cx cy 9 0 (* 2 (.-PI js/Math)))
      (.fill ctx)))
  (set! (.-fillStyle ctx) \"#ffffff\")
  (set! (.-font ctx) \"bold 16px monospace\")
  (.fillText ctx \"NEON RAVE\" 30 70))

(set-color! \"neon-pink\")
(set-screen-effect! \"custom\")
(set-custom-draw! rave)
(toggle-spin! true)"]
    
    [preset-card "Matrix Digital" "Terminal-style code streams"
     ";; Setup Matrix screen effect and stop rotation
(set-color! \"black\")
(set-screen-text! \"DEEP DECRYPT...\")
(set-screen-effect! \"matrix\")
(toggle-spin! false)"]
    
    [preset-card "Lisp Sinewave" "Pulsing sine frequencies drawn to screen"
     "(defn sinewave [ctx w h t]
  (set! (.-fillStyle ctx) \"#090d16\")
  (.fillRect ctx 0 0 w h)
  
  (set! (.-strokeStyle ctx) \"#00f2fe\")
  (set! (.-lineWidth ctx) 3)
  (.beginPath ctx)
  (dotimes [x w]
    (let [y (+ (/ h 2) (* 60 (sin (+ (/ t 120) (/ x 30)))))]
      (if (= x 0)
        (.moveTo ctx x y)
        (.lineTo ctx x y))))
  (.stroke ctx)
  
  (set! (.-strokeStyle ctx) \"#ff007f\")
  (set! (.-lineWidth ctx) 2)
  (.beginPath ctx)
  (dotimes [x w]
    (let [y (+ (/ h 2) (* 40 (cos (+ (/ t 180) (/ x 20)))))]
      (if (= x 0)
        (.moveTo ctx x y)
        (.lineTo ctx x y))))
  (.stroke ctx))

(set-color! \"classic\")
(set-screen-effect! \"custom\")
(set-custom-draw! sinewave)"]
    
    [preset-card "Gold Standard" "Vintage iPod styling"
     "(set-color! \"gold\")
(set-screen-text! \"VINTAGE GOLD\")
(set-screen-effect! \"visualizer\")
(toggle-spin! true)"]]])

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
        :on-change #(swap! app-state assoc :repl-input (-> % .-target .-value))
        :on-key-down (fn [e]
                       (when (= (.-key e) "Enter")
                         (let [input (:repl-input @app-state)]
                           (swap! app-state assoc :repl-input "")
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

(defn app []
  (let [state @app-state]
    [:div {:style {:display "flex" :flex-direction "column" :height "100vh"}}
     [header]
     [:main
      ;; Left Panel: Code & Logs
      [:div.editor-panel
       [:div.panel-tabs
        [:button.tab-btn
         {:class (when (= (:active-tab state) :editor) "active")
          :on-click #(swap! app-state assoc :active-tab :editor)}
         "Source Editor"]
        [:button.tab-btn
         {:class (when (= (:active-tab state) :docs) "active")
          :on-click #(swap! app-state assoc :active-tab :docs)}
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
        [:button.icon-btn {:title "Toggle Spin" :on-click #(swap! app-state update-in [:ipod-state :spinning] not)} "↻"]
        [:button.icon-btn {:title "Toggle Play/Pause" :on-click #(swap! app-state update-in [:ipod-state :playing] not)} "⏯"]
        [:button.icon-btn {:title "Reset View" :on-click #(when-let [r @three-refs] (.reset (:controls r)))} "⌂"]]]]]))

;; =============================================================================
;; 9. Application Entrypoint
;; =============================================================================

(defn init []
  ;; Print info to console
  (js/console.log "Starting ClojureScript v0-iPod REPL...")
  (let [el (js/document.getElementById "app")]
    (when el
      (rdom/render [app] el))))

(defn after-load []
  ;; Hook for shadow-cljs hot-reloading
  (js/console.log "Code hot-reloaded! Redrawing...")
  (init))
