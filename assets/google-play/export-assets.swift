import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

// Mechanical store export only: keep the generated artwork, scale uniformly and encode PNG.
func exportPNG(source: URL, destination: URL, width: Int, height: Int, alpha: Bool) throws {
    guard let input = CGImageSourceCreateWithURL(source as CFURL, nil),
          let image = CGImageSourceCreateImageAtIndex(input, 0, nil),
          let space = CGColorSpace(name: CGColorSpace.sRGB),
          let context = CGContext(data: nil, width: width, height: height,
                                  bitsPerComponent: 8, bytesPerRow: width * 4, space: space,
                                  bitmapInfo: (alpha ? CGImageAlphaInfo.premultipliedLast : CGImageAlphaInfo.noneSkipLast).rawValue)
    else { throw NSError(domain: "BillCueAssetExport", code: 1) }
    context.interpolationQuality = .high
    let scale = max(CGFloat(width) / CGFloat(image.width), CGFloat(height) / CGFloat(image.height))
    let rect = CGRect(x: (CGFloat(width) - CGFloat(image.width) * scale) / 2,
                      y: (CGFloat(height) - CGFloat(image.height) * scale) / 2,
                      width: CGFloat(image.width) * scale, height: CGFloat(image.height) * scale)
    context.draw(image, in: rect)
    guard let result = context.makeImage(),
          let output = CGImageDestinationCreateWithURL(destination as CFURL, UTType.png.identifier as CFString, 1, nil)
    else { throw NSError(domain: "BillCueAssetExport", code: 2) }
    CGImageDestinationAddImage(output, result, nil)
    guard CGImageDestinationFinalize(output) else { throw NSError(domain: "BillCueAssetExport", code: 3) }
}
let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent("assets/google-play")
try exportPNG(source: root.appendingPathComponent("originals/bill-cue-icon-v1.png"),
              destination: root.appendingPathComponent("bill-cue-icon-512-v1.png"), width: 512, height: 512, alpha: true)
try exportPNG(source: root.appendingPathComponent("originals/bill-cue-feature-v2.png"),
              destination: root.appendingPathComponent("bill-cue-feature-1024x500-v2.png"), width: 1024, height: 500, alpha: false)
