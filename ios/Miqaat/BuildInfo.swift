import Foundation

/// Read-only build identity, surfaced in Settings so it's obvious which build is
/// actually installed (handy to confirm a device refresh). The marketing
/// version and build number come from the standard Info.plist keys; the short
/// git SHA and UTC build time are stamped into the built Info.plist by the
/// "Stamp build info" post-build script (see project.yml), so they only appear
/// in a real Xcode/CLI build, not in previews.
enum BuildInfo {
    static var version: String {
        info("CFBundleShortVersionString") ?? "?"
    }

    static var build: String {
        info("CFBundleVersion") ?? "?"
    }

    static var gitCommit: String? { info("GitCommit") }

    static var buildDate: String? { info("BuildDate") }

    /// One compact line, e.g. `v0.1.0 (1) · a1b2c3d · 2026-12-04 01:30 UTC`.
    static var summary: String {
        var parts = ["v\(version) (\(build))"]
        if let commit = gitCommit { parts.append(commit) }
        if let date = buildDate { parts.append(date) }
        return parts.joined(separator: " · ")
    }

    private static func info(_ key: String) -> String? {
        guard let value = Bundle.main.infoDictionary?[key] as? String,
              !value.isEmpty else { return nil }
        return value
    }
}
