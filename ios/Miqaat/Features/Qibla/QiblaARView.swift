import SwiftUI
import ARKit
import SceneKit
import simd

/// Drives the AR Qibla: owns the live offset between where the camera points
/// and the true Qibla bearing, the lock-in state, and the one-shot haptic when
/// the user lands on the Qibla. Updated every frame from the AR session.
///
/// The world is run with `worldAlignment = .gravityAndHeading`, so ARKit aligns
/// the scene's −Z axis to **true north** and +X to east using the device
/// compass. That lets us place the Kaaba marker at the Qibla bearing in world
/// space and read the camera's real-world heading straight off its transform —
/// the same true-north frame the `Qibla` bearing is computed in.
final class QiblaARController: NSObject, ObservableObject {
    /// Signed horizontal angle from the camera's forward direction to the
    /// Qibla, degrees, normalised to −180…180. Positive ⇒ Qibla is to the right.
    @Published var offsetDegrees: Double = 0
    /// True while the camera is pointed within the lock threshold of the Qibla.
    @Published var isAligned = false
    /// World tracking is settled (otherwise: ask the user to move the phone).
    @Published var isReady = false

    /// Target bearing, degrees from true north (0–360). Re-places the marker.
    var bearing: Double = 0 {
        didSet { DispatchQueue.main.async { [weak self] in self?.placeMarker() } }
    }

    private weak var sceneView: ARSCNView?
    private var markerNode: SCNNode?
    private var lockedIn = false
    private let lockThreshold = 6.0      // ±° counted as a fresh lock
    private let releaseThreshold = 12.0  // leave the lock beyond this (hysteresis)

    private let impact = UIImpactFeedbackGenerator(style: .medium)
    private let success = UINotificationFeedbackGenerator()

    /// Brand amber (`Theme.primary`, HSL 33 51% 62%).
    private static let gold = UIColor(red: 0.831, green: 0.659, blue: 0.420, alpha: 1)

    // MARK: Lifecycle

    func attach(_ view: ARSCNView) {
        sceneView = view
        view.scene = SCNScene()
        view.delegate = self
        view.automaticallyUpdatesLighting = true
        view.antialiasingMode = .multisampling4X
        view.rendersContinuously = true
        impact.prepare()
        success.prepare()
        addLighting()
        placeMarker()
    }

    func resume() {
        guard let sceneView, ARWorldTrackingConfiguration.isSupported else { return }
        let cfg = ARWorldTrackingConfiguration()
        cfg.worldAlignment = .gravityAndHeading
        cfg.planeDetection = []
        sceneView.session.run(cfg, options: [.resetTracking, .removeExistingAnchors])
    }

    func pause() { sceneView?.session.pause() }

    // MARK: Scene

    private func addLighting() {
        guard let scene = sceneView?.scene else { return }
        let ambient = SCNNode()
        ambient.light = SCNLight()
        ambient.light?.type = .ambient
        ambient.light?.intensity = 600
        ambient.light?.color = UIColor(white: 1, alpha: 1)
        scene.rootNode.addChildNode(ambient)

        let key = SCNNode()
        key.light = SCNLight()
        key.light?.type = .directional
        key.light?.intensity = 900
        key.eulerAngles = SCNVector3(-Float.pi / 3, Float.pi / 4, 0)
        scene.rootNode.addChildNode(key)
    }

    private func placeMarker() {
        guard let scene = sceneView?.scene else { return }
        markerNode?.removeFromParentNode()

        let b = bearing * .pi / 180
        let distance: Float = 6
        // North = −Z, East = +X in the gravity-and-heading world frame.
        let x = Float(sin(b)) * distance
        let z = -Float(cos(b)) * distance

        let container = SCNNode()
        container.position = SCNVector3(x, -0.4, z)

        let kaaba = Self.makeKaaba()
        container.addChildNode(kaaba)
        container.addChildNode(Self.makeBeam())
        container.addChildNode(Self.makeHalo())

        // Gentle vertical bob so it reads as a live marker, not a decal.
        let up = SCNAction.moveBy(x: 0, y: 0.12, z: 0, duration: 1.6)
        up.timingMode = .easeInEaseOut
        kaaba.runAction(.repeatForever(.sequence([up, up.reversed()])))

        scene.rootNode.addChildNode(container)
        markerNode = container
    }

    /// A stylised Kaaba: a near-black cube with the kiswah's gold band near the
    /// top. Procedural so the app ships no binary 3D asset.
    private static func makeKaaba() -> SCNNode {
        let size: CGFloat = 1.3
        let box = SCNBox(width: size, height: size, length: size, chamferRadius: 0.015)
        let black = SCNMaterial()
        black.diffuse.contents = UIColor(white: 0.06, alpha: 1)
        black.lightingModel = .physicallyBased
        black.roughness.contents = 0.55
        black.metalness.contents = 0.0
        box.materials = [black]
        let node = SCNNode(geometry: box)

        let bandHeight: CGFloat = 0.2
        let band = SCNBox(width: size + 0.015, height: bandHeight, length: size + 0.015, chamferRadius: 0)
        let goldMat = SCNMaterial()
        goldMat.diffuse.contents = gold
        goldMat.emission.contents = gold.withAlphaComponent(0.6)
        goldMat.lightingModel = .physicallyBased
        goldMat.metalness.contents = 0.8
        goldMat.roughness.contents = 0.3
        band.materials = [goldMat]
        let bandNode = SCNNode(geometry: band)
        bandNode.position = SCNVector3(0, Float(size / 2 - bandHeight), 0)
        node.addChildNode(bandNode)
        return node
    }

    /// A soft gold pillar of light rising from the ground through the marker, so
    /// the Qibla "spot" is unmistakable once it's on screen.
    private static func makeBeam() -> SCNNode {
        let beam = SCNCylinder(radius: 0.07, height: 7)
        let mat = SCNMaterial()
        mat.diffuse.contents = gold.withAlphaComponent(0.22)
        mat.emission.contents = gold.withAlphaComponent(0.5)
        mat.blendMode = .add
        mat.writesToDepthBuffer = false
        mat.isDoubleSided = true
        beam.materials = [mat]
        let node = SCNNode(geometry: beam)
        node.position = SCNVector3(0, -2.5, 0) // base below ground, up past the cube
        return node
    }

    /// A faint gold ring behind the cube, billboarded to the camera.
    private static func makeHalo() -> SCNNode {
        let ring = SCNTorus(ringRadius: 1.4, pipeRadius: 0.025)
        let mat = SCNMaterial()
        mat.diffuse.contents = gold.withAlphaComponent(0.8)
        mat.emission.contents = gold.withAlphaComponent(0.7)
        mat.writesToDepthBuffer = false
        ring.materials = [mat]
        let node = SCNNode(geometry: ring)
        node.eulerAngles = SCNVector3(Float.pi / 2, 0, 0) // face forward
        let billboard = SCNBillboardConstraint()
        billboard.freeAxes = .Y
        node.constraints = [billboard]
        return node
    }

    // MARK: Per-frame heading

    private func update(from camera: ARCamera) {
        let ready: Bool
        if case .normal = camera.trackingState { ready = true } else { ready = false }

        // Camera forward is the −Z column of its transform. Project to the
        // horizontal plane and read its bearing in the true-north world frame.
        let t = camera.transform
        let forwardX = -t.columns.2.x
        let forwardZ = -t.columns.2.z
        let camBearing = atan2(Double(forwardX), Double(-forwardZ)) * 180 / .pi
        let camNorm = (camBearing + 360).truncatingRemainder(dividingBy: 360)

        var diff = bearing - camNorm
        if diff > 180 { diff -= 360 }
        if diff < -180 { diff += 360 }

        let aligned: Bool
        if !lockedIn, abs(diff) <= lockThreshold {
            lockedIn = true
            aligned = true
            DispatchQueue.main.async { [weak self] in self?.success.notificationOccurred(.success) }
        } else if lockedIn, abs(diff) > releaseThreshold {
            lockedIn = false
            aligned = false
        } else {
            aligned = lockedIn
        }

        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            self.offsetDegrees = diff
            if self.isReady != ready { self.isReady = ready }
            if self.isAligned != aligned { self.isAligned = aligned }
        }
    }
}

// MARK: - ARSCNViewDelegate (per-frame tick)

extension QiblaARController: ARSCNViewDelegate {
    func renderer(_ renderer: SCNSceneRenderer, updateAtTime time: TimeInterval) {
        guard let frame = sceneView?.session.currentFrame else { return }
        update(from: frame.camera)
    }
}

// MARK: - SwiftUI bridge

/// Hosts the `ARSCNView` and wires it to the controller. Runs the session on
/// appear and pauses it when the view goes away (tab switch / backgrounding).
struct ARSceneContainer: UIViewRepresentable {
    @ObservedObject var controller: QiblaARController

    func makeUIView(context: Context) -> ARSCNView {
        let view = ARSCNView(frame: .zero)
        controller.attach(view)
        // The session is started from the screen's .onAppear (and re-started on
        // tab re-entry, where makeUIView does not run again).
        return view
    }

    func updateUIView(_ uiView: ARSCNView, context: Context) {}

    static func dismantleUIView(_ uiView: ARSCNView, coordinator: ()) {
        uiView.session.pause()
    }
}
