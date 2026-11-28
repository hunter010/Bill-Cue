import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

// Mechanical export: uniform cover scaling, top alignment to preserve all marketing text.
// The phone was intentionally composed extending past the bottom; trim only that lower edge.
let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent("assets/google-play/screenshots")
let files = [("01-overview-v1", "01-overview-1080x1920"),
             ("02-manage-v2", "02-manage-1080x1920"),
             ("03-reminders-v2", "03-reminders-1080x1920")]
for (sourceName, outputName) in files {
    let inputURL = root.appendingPathComponent("originals/\(sourceName).png")
    guard let source = CGImageSourceCreateWithURL(inputURL as CFURL, nil),
          let image = CGImageSourceCreateImageAtIndex(source, 0, nil),
          let colorSpace = CGColorSpace(name: CGColorSpace.sRGB),
          let context = CGContext(data: nil, width: 1080, height: 1920, bitsPerComponent: 8,
                                  bytesPerRow: 1080 * 4, space: colorSpace,
                                  bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)
    else { fatalError("Could not read or allocate \(sourceName)") }
    let scale = max(1080 / CGFloat(image.width), 1920 / CGFloat(image.height))
    let w = CGFloat(image.width) * scale
    let h = CGFloat(image.height) * scale
    context.interpolationQuality = .high
    context.draw(image, in: CGRect(x: (1080 - w) / 2, y: 1920 - h, width: w, height: h))
    let outputURL = root.appendingPathComponent("\(outputName).png")
    guard let result = context.makeImage(),
          let destination = CGImageDestinationCreateWithURL(outputURL as CFURL, UTType.png.identifier as CFString, 1, nil)
    else { fatalError("Could not create \(outputName)") }
    CGImageDestinationAddImage(destination, result, nil)
    guard CGImageDestinationFinalize(destination) else { fatalError("Could not save \(outputName)") }
}
