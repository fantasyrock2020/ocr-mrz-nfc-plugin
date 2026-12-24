import Flutter
import AVFoundation
import UIKit
import Vision

public class OcrMrzNfcFacePlugin: NSObject, FlutterPlugin, OcrMrzNfcFacePluginApi {
    private weak var registrar: FlutterPluginRegistrar?
    private var cameraScanner: MrzScannerViewController?
    
    public static func register(with registrar: FlutterPluginRegistrar) {
        let instance = OcrMrzNfcFacePlugin()
        instance.registrar = registrar
        OcrMrzNfcFacePluginApiSetup.setUp(binaryMessenger: registrar.messenger(), api: instance)
    }
    
    public func parseMrz(text: String) throws -> [String?: Any?]? {
        let lines = text.components(separatedBy: .newlines)
            .map { $0.uppercased().replacingOccurrences(of: " ", with: "") }
        return MrzParser.extract(from: lines)
    }
    
    public func parseMrzLines(lines: [String]) throws -> [String?: Any?]? {
        let normalized = lines.map { $0.uppercased().replacingOccurrences(of: " ", with: "") }
        return MrzParser.extract(from: normalized)
    }
    
    public func parseMrzFromBytes(bytes: FlutterStandardTypedData, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        guard !bytes.data.isEmpty else {
            completion(.failure(PigeonError(code: "INVALID_ARGUMENT", message: "Bytes parameter is required", details: nil)))
            return
        }
        parseMrzImage(Data(bytes.data), completion: completion)
    }
    
    public func parseMrzFromImage(path: String, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        guard !path.isEmpty else {
            completion(.failure(PigeonError(code: "INVALID_ARGUMENT", message: "Image path is required", details: nil)))
            return
        }
        
        let url = URL(fileURLWithPath: path)
        guard FileManager.default.fileExists(atPath: url.path) else {
            completion(.failure(PigeonError(code: "FILE_NOT_FOUND", message: "File does not exist: \(path)", details: nil)))
            return
        }
        
        guard let data = try? Data(contentsOf: url) else {
            completion(.failure(PigeonError(code: "IMAGE_LOAD_FAILED", message: "Could not load image: \(path)", details: nil)))
            return
        }
        parseMrzImage(data, completion: completion)
    }
    
    private func parseMrzImage(_ data: Data, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        let request = VNRecognizeTextRequest { request, error in
            if let error {
                completion(.failure(PigeonError(code: "PROCESSING_FAILED", message: "Vision failed to process image: \(error.localizedDescription)", details: nil)))
                return
            }
            
            let observations = request.results as? [VNRecognizedTextObservation] ?? []
            let lines = observations
                .compactMap { $0.topCandidates(1).first?.string }
                .filter { $0.contains("<<") }
            
            completion(.success(MrzParser.extract(from: lines)))
        }
        request.recognitionLevel = .accurate
        request.usesLanguageCorrection = false
        request.recognitionLanguages = ["en-US"]
        
        DispatchQueue.global(qos: .userInitiated).async {
            do {
                let handler = VNImageRequestHandler(data: data, options: [:])
                try handler.perform([request])
            } catch {
                completion(.failure(PigeonError(code: "IMAGE_LOAD_FAILED", message: "Could not decode image: \(error.localizedDescription)", details: nil)))
            }
        }
    }
    
    public func parseOcrFromBytes(bytes: FlutterStandardTypedData, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        parseOcrResult(Data(bytes.data), completion: completion)
    }
    
    public func parseOcrFromImage(path: String, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        guard let data = try? Data(contentsOf: URL(fileURLWithPath: path)) else {
            completion(.success(nil))
            return
        }
        parseOcrResult(data, completion: completion)
    }
    
    public func openCamera(data: [String?: Any?]?) async throws -> [String?: Any?]? {
        guard AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back) != nil else {
            throw PigeonError(code: "CAMERA_UNAVAILABLE", message: "No back camera on this device", details: nil)
        }
        
        let mrzConfig = data?["mrzConfig"] as? [String?: Any?]
        let title = mrzConfig?["title"] as? String ?? "Dat the CCCD / Ho chieu vao khung"
        
        return try await withCheckedThrowingContinuation { continuation in
            DispatchQueue.main.async {
                guard let presenter = self.registrar?.viewController else {
                    continuation.resume(throwing: PigeonError(code: "NO_VIEW_CONTROLLER", message: "Plugin requires a foreground iOS view controller", details: nil))
                    return
                }
                
                let scanner = MrzScannerViewController(title: title) { [weak self] result in
                    self?.cameraScanner = nil
                    continuation.resume(returning: result)
                }
                self.cameraScanner = scanner
                presenter.present(scanner, animated: true)
            }
        }
    }
    
    public func closeCamera() throws -> Bool {
        DispatchQueue.main.async { self.cameraScanner?.closeScannerManually() }
        return true
    }
    
    public func isNfcSupported() throws -> Bool { false }
    public func isNfcEnabled() throws -> Bool { false }
    
    public func startScanNfc(docNumber: String, birthDate: String, expiryDate: String) async throws -> [String?: Any?]? {
        throw PigeonError(code: "NFC_UNAVAILABLE", message: "NFC scanning is not implemented on iOS yet", details: nil)
    }
    
    public func stopScanNfc() throws -> Bool { true }
    
    private func parseOcrResult(_ data: Data, completion: @escaping (Result<[String?: Any?]?, Error>) -> Void) {
        parseOcrText(data) { result in
            switch result {
            case .success(let text):
                guard let text else {
                    completion(.success(nil))
                    return
                }
                completion(.success([
                    "idNumber": "",
                    "oldIdNumber": "",
                    "fullName": "",
                    "dob": "",
                    "sex": "",
                    "address": "",
                    "issueDate": "",
                    "fullText": text
                ]))
            case .failure(let error):
                completion(.failure(error))
            }
        }
    }
    
    private func parseOcrText(_ data: Data, completion: @escaping (Result<String?, Error>) -> Void) {
        guard let image = UIImage(data: data), let cgImage = image.cgImage else {
            completion(.success(nil))
            return
        }
        
        let request = VNRecognizeTextRequest { request, error in
            if let error {
                completion(.failure(error))
                return
            }
            let text = (request.results as? [VNRecognizedTextObservation])?
                .compactMap { $0.topCandidates(1).first?.string }
                .joined(separator: "\n")
            completion(.success(text))
        }
        request.recognitionLevel = .accurate
        request.usesLanguageCorrection = false
        
        DispatchQueue.global(qos: .userInitiated).async {
            let handler = VNImageRequestHandler(cgImage: cgImage, options: [:])
            do { try handler.perform([request]) }
            catch { completion(.failure(error)) }
        }
    }
}
