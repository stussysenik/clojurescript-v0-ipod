(ns app.three
  (:require ["three" :as three]
            ["three/examples/jsm/controls/OrbitControls.js" :refer [OrbitControls]]
            [app.db :refer [app-state interaction-state three-refs screen-canvas screen-ctx]]
            [app.events :refer [dispatch!]]
            [app.draw :refer [draw-os-screen!]]))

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

(defn get-wheel-angle [point ipod-group]
  (let [local-pt (.worldToLocal ^js ipod-group (.clone ^js point))
        dx (.-x ^js local-pt)
        dy (- (.-y ^js local-pt) -1.2)]
    (js/Math.atan2 dy dx)))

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
                            (dispatch! [:toggle-play!])
                            (dispatch! [:drain-battery! 5]))
                          (let [angle (get-wheel-angle pt ipod-group)]
                            (dispatch! [:charge-battery! 1])
                            (dispatch! [:set-interaction-dragging! true angle]))))))))
              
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
                          (dispatch! [:update-interaction-angle! angle])
                          (dispatch! [:seek-song! delta])))))))
              
              on-mouseup
              (fn [e]
                (set! (.-enabled controls) true)
                (dispatch! [:set-interaction-dragging! false 0]))]
          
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
                        (dispatch! [:tick-song!]))
                      
                      ;; Slow battery discharge logic
                      (when (and (:playing ipod-st) (= 0 (mod (int t) 600)))
                        (dispatch! [:drain-battery! 1]))
                      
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
