// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "BaiVietCore",
    platforms: [
        .iOS(.v16),
        .macOS(.v13)
    ],
    products: [
        .library(
            name: "BaiVietCore",
            targets: ["BaiVietCore"]
        )
    ],
    targets: [
        .target(
            name: "BaiVietCore",
            path: "Sources/BaiVietCore"
        ),
        .testTarget(
            name: "BaiVietCoreTests",
            dependencies: ["BaiVietCore"],
            path: "Tests/BaiVietCoreTests"
        )
    ]
)
