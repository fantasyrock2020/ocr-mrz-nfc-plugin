import Flutter
import UIKit

public class OcrMrzNfcFacePlugin: NSObject, FlutterPlugin, OcrMrzNfcFacePluginApi {
  public static func register(with registrar: FlutterPluginRegistrar) {
    let instance = OcrMrzNfcFacePlugin()
    OcrMrzNfcFacePluginApiSetup.setUp(binaryMessenger: registrar.messenger(), api: instance)
  }

  public func getPlatformVersion() throws -> String {
    return "iOS " + UIDevice.current.systemVersion
  }
}
