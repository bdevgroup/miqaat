import Foundation
import AVFoundation

/// Converts a user-picked audio file into a notification-legal sound clip:
/// Linear PCM in a CAF container, trimmed to ≤30s. iOS plays a custom
/// `UNNotificationSound` only for short (≤30s) PCM/AIFF/WAV/CAF files, so an
/// MP3/M4A must be decoded (AVAssetReader) and re-encoded as PCM
/// (AVAssetWriter). The desktop does the equivalent with ffmpeg in
/// `copy-audio.sh`; on-device there is no ffmpeg, so we use AVFoundation.
enum AthanConverter {
    enum ConversionError: Error { case noAudioTrack, cannotRead, cannotWrite, failed }

    /// iOS caps a notification sound at 30s; stay just under it.
    static let maxSeconds: Double = 29

    /// 44.1 kHz, 16-bit, mono Linear PCM — small and universally playable as a
    /// notification sound. Used for both the reader output and the writer input.
    private static let pcmSettings: [String: Any] = [
        AVFormatIDKey: kAudioFormatLinearPCM,
        AVSampleRateKey: 44_100,
        AVNumberOfChannelsKey: 1,
        AVLinearPCMBitDepthKey: 16,
        AVLinearPCMIsFloatKey: false,
        AVLinearPCMIsBigEndianKey: false,
        AVLinearPCMIsNonInterleaved: false,
    ]

    static func makeNotificationCAF(from source: URL, to dest: URL) async throws {
        let asset = AVURLAsset(url: source)
        guard let track = try await asset.loadTracks(withMediaType: .audio).first else {
            throw ConversionError.noAudioTrack
        }
        let duration = try await asset.load(.duration)
        let cap = CMTime(seconds: maxSeconds, preferredTimescale: 44_100)
        let end = CMTimeMinimum(duration, cap)

        let reader = try AVAssetReader(asset: asset)
        reader.timeRange = CMTimeRange(start: .zero, duration: end)
        let output = AVAssetReaderTrackOutput(track: track, outputSettings: pcmSettings)
        output.alwaysCopiesSampleData = false
        guard reader.canAdd(output) else { throw ConversionError.cannotRead }
        reader.add(output)

        try? FileManager.default.removeItem(at: dest)
        let writer = try AVAssetWriter(outputURL: dest, fileType: .caf)
        let input = AVAssetWriterInput(mediaType: .audio, outputSettings: pcmSettings)
        input.expectsMediaDataInRealTime = false
        guard writer.canAdd(input) else { throw ConversionError.cannotWrite }
        writer.add(input)

        guard reader.startReading() else { throw reader.error ?? ConversionError.cannotRead }
        guard writer.startWriting() else { throw writer.error ?? ConversionError.cannotWrite }
        writer.startSession(atSourceTime: .zero)

        let queue = DispatchQueue(label: "com.developbettersolutions.miqaat.athan-convert")
        await withCheckedContinuation { (cont: CheckedContinuation<Void, Never>) in
            input.requestMediaDataWhenReady(on: queue) {
                while input.isReadyForMoreMediaData {
                    guard let buffer = output.copyNextSampleBuffer() else {
                        input.markAsFinished()
                        cont.resume()
                        return
                    }
                    if !input.append(buffer) {
                        reader.cancelReading()
                        input.markAsFinished()
                        cont.resume()
                        return
                    }
                }
            }
        }

        await withCheckedContinuation { (cont: CheckedContinuation<Void, Never>) in
            writer.finishWriting { cont.resume() }
        }

        guard writer.status == .completed, reader.status == .completed else {
            try? FileManager.default.removeItem(at: dest)
            throw writer.error ?? reader.error ?? ConversionError.failed
        }
    }
}
